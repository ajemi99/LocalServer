# NET Package

## URLEncoder

Encodes a string into `application/x-www-form-urlencoded` format. Special
characters are percent-encoded and spaces become `+`.

Used in this server to build safe HTML `href` attributes for directory listings
(`StaticFileHandler`) and to encode cookie name/value pairs (`Cookie`). The
server replaces the resulting `+` with `%20` so spaces stay literal in paths.

```java
String href = URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20");
```

## URLDecoder

Decodes an `application/x-www-form-urlencoded` string back to its original form.
Percent-encoded sequences (`%XX`) are converted back to bytes and `+` becomes a
space.

Used in this server to decode the request path (`Router`) and cookie name/value
pairs from the `Cookie` header (`Cookie`).

```java
path = URLDecoder.decode(rawPath.replace("+", "%2B"), StandardCharsets.UTF_8);
```

## InetSocketAddress

Represents an IP address and port pair. Used to bind listening sockets to a
specific host/port and to inspect the local/remote address of a connected
channel.

Used in `Server` to bind each `ServerSocketChannel`, in `EventLoop` to read the
client's local port, and in `CGIHandler` to obtain the client's remote address.

```java
server.bind(new InetSocketAddress(epoint.address(), epoint.port()));
```

## StandardSocketOptions

- A socket option is a configuration setting that controlls how a os-level socket should behave and StandardSocketOptions are the java representation of those options
- the option used in this server sockets is **_SO_REUSEADDR_**

### SO_REUSEADDR

this option controls address reuse when binding a socket with this option disabled binding can fail because of socket state left by previous server connections
,like Tcp connection in TIME_WAIT