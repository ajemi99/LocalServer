# Event Loop

This document explains how the server accepts connections, reads from sockets,
processes HTTP requests, and writes responses back — all on a single thread using
Java NIO non-blocking I/O.

## Architecture overview

The server is built around three cooperating classes:

| Class | Responsibility |
|-------|----------------|
| `Server` | Binds listening sockets, opens the `Selector`, starts the loop |
| `EventLoop` | The single-threaded `while (running)` loop that multiplexes channels |
| `Connection` | Per-client state: growing request buffer, response buffer, parsing progress |
| `HttpRequestProcessor` | Reads bytes, parses HTTP, resolves sessions, routes, builds responses |

`Server.start()` (`src/main/java/com/localserver/server/Server.java:44`) creates one
`ServerSocketChannel` per configured port, sets it non-blocking, and registers it
with the `Selector` for `OP_ACCEPT`. It then hands the selector to
`EventLoop.run()` which blocks forever until `stop()` is called.

## The event loop

`EventLoop.run()` (`src/main/java/com/localserver/server/EventLoop.java:87`) is the
heart of the server:

```java
while (running) {
    selector.select(Constants.Server.SELECTOR_TIMEOUT_MS);
    // ... reap idle connections ...
    // ... process selected keys: ACCEPT / READ / WRITE ...
}
```

On every iteration:

1. `selector.select()` blocks until at least one registered channel is ready for an
   I/O operation (accept, read, or write), or the timeout expires.
2. Idle connections are reaped: any `Connection` whose `lastActivity` is older than
   `IDLE_TIMEOUT_MS` is closed (`Connection.isIdle`, `Connection.java:70`).
3. Each ready `SelectionKey` is dispatched:
   - `isAcceptable()` → `acceptClient`
   - `isReadable()` → `readClient`
   - `isWritable()` → `writeClient`

Only one thread runs this loop, so there are no locks and no thread-safety issues
with connection state.

## 1. Accepting connections

`acceptClient` (`EventLoop.java:40`) is invoked when a `ServerSocketChannel` key is
acceptable:

```java
ServerSocketChannel serverChannel = (ServerSocketChannel) key.channel();
SocketChannel client = serverChannel.accept();
client.configureBlocking(false);
Connection connection = new Connection();
connection.localPort = ((InetSocketAddress) client.getLocalAddress()).getPort();
client.register(selector, SelectionKey.OP_READ, connection);
```

- `accept()` returns the new `SocketChannel` for the client.
- The channel is set to **non-blocking** mode so reads/writes never block the loop.
- A `Connection` object is created as the key's attachment, storing per-client state.
- The channel is registered with the selector for `OP_READ` so the loop is notified
  when data arrives.

## 2. Reading from the socket buffer

`readClient` (`EventLoop.java:58`) delegates to `HttpRequestProcessor.process`
(`HttpRequestProcessor.java:35`):

```java
int bytesRead = client.read(buffer);   // buffer = connection.requestBuffer
connection.appendRequestBytes();
```

- `SocketChannel.read(ByteBuffer)` reads available bytes into `requestBuffer`
  (`ByteBuffer.allocate(CONNECTION_INITIAL_SIZE)`). It returns immediately with `0`
  if no data is ready, never blocking the loop.
- `appendRequestBytes` (`Connection.java:74`) flips the read buffer, copies its
  contents into the connection's growing `byte[] data`, and clears the read buffer
  for the next read.
- `data` grows dynamically (`Arrays.copyOf`, doubling) as more chunks arrive, so
  large uploads are accumulated without pre-allocation.
- `bytesRead == -1` means the client closed the connection; the channel is closed
  and the key cancelled.

## 3. Processing the request

`HttpRequestProcessor.process` (`HttpRequestProcessor.java:35`) drives the full
request lifecycle for one connection:

### Step A — Wait until the request is ready (headers)

The processor first locates the end of the headers:

```java
if (connection.headerEnd == -1) {
    connection.headerEnd = HttpParser.findHeaderEnd(connection.data, connection.length);
}
```

`HttpParser.findHeaderEnd` (`HttpParser.java:17`) scans the accumulated bytes for
the `\r\n\r\n` sequence that terminates the header section.

- If not found yet and the accumulated size exceeds `MAX_HEADER_SIZE`, a `413`
  (Payload Too Large) error is queued and the key switches to `OP_WRITE`.
- If not found yet and within limits, the method returns early; the connection stays
  registered for `OP_READ` and the loop will call `process` again when more bytes
  arrive. This is how the server **waits for the request to be ready** without
  blocking.

### Step B — Parse the HTTP headers

Once `headerEnd != -1`, `HttpParser.parse` (`HttpParser.java:27`) is invoked on the
header bytes (`data[0 .. headerEnd+4]`):

- Splits the request line into `method`, `path`, `version`.
- Validates method (`[A-Z]+`), path (starts with `/`), version (`HTTP/1.0` /
  `HTTP/1.1`).
- Parses each `Name: Value` header line into a case-insensitive `TreeMap`.
- Parses the `Cookie` header into `Cookie` objects.
- For `HTTP/1.1`, requires the `Host` header (400 if missing).

The result is stored in `connection.pending` (`HttpRequest`). The raw body bytes
following `\r\n\r\n` are kept in `connection.data` starting at `bodyStart =
headerEnd + 4`.

### Step C — Search for necessary headers

The processor inspects key headers to decide how to read the body:

- **`Content-Length`** → `HttpParser.getContentLength` reads the announced body size.
  If it exceeds the server's `clientMaxBodySize`, a `413` is queued and the key
  switches to `OP_WRITE`.
- **`Transfer-Encoding`** → if `chunked`, a `ChunkedDecoder` is created to decode the
  body incrementally. Any other value (or chunked + Content-Length) throws `400`.

### Step D — Wait for the body to be ready

If the body is not yet fully received:

- **Chunked**: `decoder.feed(data, length)` returns `INCOMPLETE` → return early;
  the loop will call `process` again on the next read event.
- **Content-Length**: `available < contentLength` → return early; wait for more
  bytes.

Only when the complete body is present does processing continue:
- Chunked: `httpRequest.body = decoder.body()`.
- Content-Length: `httpRequest.body = Arrays.copyOfRange(data, bodyStart,
  bodyStart + contentLength)`.

### Step E — Resolve session and route

`resolveSession` (`HttpRequestProcessor.java:171`) reads the session cookie from the
request, looks it up in `SessionManager`, or creates a new session.

`Router.route` (`src/main/java/com/localserver/server/HttpRequestProcessor.java:151`)
then:
1. Selects the matching `ServerConfig` by port and `Host` header.
2. Strips the query string and percent-decodes the path.
3. Finds the longest-matching `RouteConfig`.
4. Checks the method is allowed (405 otherwise).
5. Follows redirects if configured.
6. Dispatches to the handler:
   - `GET` → `StaticFileHandler`
   - `POST` → `UploadHandler`
   - `DELETE` → `UploadHandler`

The handler returns an `HttpResponse`.

## 4. Generating the response

The handler produces an `HttpResponse` (`status`, `contentType`, `body`,
`extraHeaders`, optional `Set-Cookie` headers). `HttpResponse.build()`
(`src/main/java/com/localserver/http/HttpResponse.java:42`) serializes it to a single
byte array:

```
HTTP/1.1 <status>\r\n
Content-Type: <contentType>\r\n
Content-Length: <body.length>\r\n
<extraHeaders>
<Set-Cookie headers...>
\r\n
<raw body bytes>
```

Headers use UTF-8; the body is raw bytes (never text-converted, so binary files
and uploads are preserved intact).

The byte array is wrapped in the connection's `responseBuffer`:

```java
connection.responseBuffer = ByteBuffer.wrap(httpResponse.build());
connection.reset();
key.interestOps(SelectionKey.OP_WRITE);
```

`Connection.reset` (`Connection.java:55`) clears per-request state (`length`,
`headerEnd`, `pending`, `contentLength`, `decoder`) so the same `Connection` can
serve the next keep-alive request. The key interest is switched to `OP_WRITE` so
the loop is notified when the socket is ready to accept more outbound data.

## 5. Writing the response back via the buffer

`writeClient` (`EventLoop.java:64`) is invoked when a client channel key is writable:

```java
SocketChannel client = (SocketChannel) key.channel();
Connection connection = (Connection) key.attachment();
ByteBuffer response = connection.responseBuffer;
client.write(response);
if (!response.hasRemaining()) {
    if (connection.closeAfterWrite) {
        closeClient(key, client);
    } else {
        key.interestOps(SelectionKey.OP_READ);
    }
}
```

- `SocketChannel.write(ByteBuffer)` writes as many bytes as the socket buffer
  accepts, returning immediately (non-blocking). Partial writes are handled because
  `response` retains its position; the loop will be notified again when more write
  capacity is available.
- When the entire response has been written (`!response.hasRemaining()`):
  - If `closeAfterWrite` is true (errors, `Connection: close`, or one-shot
    responses), the channel is closed and the key cancelled.
  - Otherwise the key switches back to `OP_READ` to serve the next request on the
    same keep-alive connection.

## Error handling

Any exception thrown during processing is caught by the event loop
(`EventLoop.java:128`). The channel is closed, the key cancelled, and the loop
continues serving other clients — a single bad request never crashes the server.

## Summary of the flow

```
Server.start()
  ├─ bind ServerSocketChannel per port (non-blocking)
  ├─ register with Selector for OP_ACCEPT
  └─ EventLoop.run()
       ├─ selector.select()  ← wait for I/O events
       ├─ OP_ACCEPT  → acceptClient()   → new SocketChannel, new Connection, register OP_READ
       ├─ OP_READ    → readClient()     → client.read(buffer) → append to growing data[]
       │                                      findHeaderEnd()  → wait until \r\n\r\n
       │                                      HttpParser.parse() → method, path, headers, cookies
       │                                      check Content-Length / Transfer-Encoding
       │                                      wait until body complete
       │                                      resolveSession()
       │                                      Router.route() → handler → HttpResponse
       │                                      responseBuffer = ByteBuffer.wrap(response.build())
       │                                      switch key to OP_WRITE
       └─ OP_WRITE   → writeClient()    → client.write(responseBuffer)
                                                  → done? close or switch back to OP_READ
```

All of this happens on one thread, one selector, with no blocking I/O calls.