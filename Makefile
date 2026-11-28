# Load environment variables from .env if it exists
ifneq (,$(wildcard ./.env))
    include .env
    export
endif

# Commands
JAVA    ?= java
JAVAC   ?= javac
MVN     ?= ./mvnw
FIND    ?= find

# Project configuration
JAR      := target/localserver-1.0.0-SNAPSHOT.jar
SRC_JAVA := $(shell $(FIND) src/main/java -name '*.java')

LOCALSERVER_CONFIG_FILE ?= config/server.json
HOST ?= localhost
PORT ?= 8080

# Runtime files
PID_FILE := .localserver.pid
LOG_DIR  := logs
LOG_FILE := $(LOG_DIR)/server.out

.PHONY: all build build-javac run-bg run-fg stop test smoke clean help

all: build

# Build
build: $(JAR)	

$(JAR): pom.xml $(SRC_JAVA)
	$(MVN) package

build-javac:
	mkdir -p "target/classes"
	$(JAVAC) -d "target/classes" $(SRC_JAVA)

# Run server in background
run-bg: $(JAR)
	@mkdir -p "$(LOG_DIR)"
	@if [ -f "$(PID_FILE)" ] && kill -0 "$$(cat "$(PID_FILE)")" 2>/dev/null; then echo "LocalServer is already running (PID: $$(cat "$(PID_FILE)"))"; exit 1; fi
	@rm -f "$(PID_FILE)"
	@nohup "$(JAVA)" -jar "$(JAR)" --config "$(LOCALSERVER_CONFIG_FILE)" \
		> "$(LOG_FILE)" 2>&1 & echo $$! > "$(PID_FILE)"
	@sleep 1
	@if ! kill -0 "$$(cat "$(PID_FILE)")" 2>/dev/null; then echo "LocalServer failed to start. Check $(LOG_FILE)"; rm -f "$(PID_FILE)"; exit 1; fi
	@echo "LocalServer started (PID: $$(cat "$(PID_FILE)"))"
	@echo "Logs: $(LOG_FILE)"

# Run server in foreground
run-fg: $(JAR)
	$(JAVA) -jar "$(JAR)" --config "$(LOCALSERVER_CONFIG_FILE)"

# Gracefully stop background server
stop:
	@if [ ! -f "$(PID_FILE)" ]; then echo "LocalServer is not running (PID file not found)"; exit 1; fi
	@PID=$$(cat "$(PID_FILE)"); if ! kill -0 "$$PID" 2>/dev/null; then echo "LocalServer process not found"; rm -f "$(PID_FILE)"; exit 1; fi; echo "Stopping LocalServer (PID: $$PID)..."; kill -TERM "$$PID"; for i in $$(seq 1 15); do if ! kill -0 "$$PID" 2>/dev/null; then rm -f "$(PID_FILE)"; echo "LocalServer stopped"; exit 0; fi; sleep 1; done; echo "LocalServer did not stop within 15 seconds"; echo "PID file preserved: $(PID_FILE)"; exit 1

# Tests
test:
	$(MVN) test

# Smoke test
smoke: build
	@echo "Run your smoke tests against http://$(HOST):$(PORT)/"

# Clean build and generated runtime files
clean:
	$(MVN) clean 2>/dev/null || true
	rm -rf "target"
	rm -f "$(PID_FILE)"
	rm -f "$(LOG_DIR)"/*

# Help
help:
	@echo "Targets:"
	@echo "  all          - Build the project (alias for build)"
	@echo "  build        - Build the JAR with Maven"
	@echo "  build-javac  - Compile sources with javac into target/classes"
	@echo "  run-bg       - Start the server in the background"
	@echo "  run-fg       - Start the server in the foreground"
	@echo "  stop         - Gracefully stop the background server"
	@echo "  test         - Run Maven tests"
	@echo "  smoke        - Display the smoke-test target URL"
	@echo "  clean        - Remove build artifacts, PID file and logs"
	@echo "  help         - Show this help message"