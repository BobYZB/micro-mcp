# Simple REST Example

This example demonstrates zero-code exposure of a plain Java REST service as MCP tools.

## What it does

* Starts a tiny REST service on `http://127.0.0.1:8081` with endpoints:
  * `GET  /api/users`       → list users
  * `GET  /api/users/{id}`  → get a user by id
  * `POST /api/users`       → create a user
* Starts `StandaloneMcpServer` on SSE transport `http://127.0.0.1:8080/mcp/sse`.
* Uses `@McpExpose` on `UserController` so the REST endpoints are discovered automatically.

## Run from Gradle

```bash
./gradlew :examples:simple-rest:run
```

## Run as a standalone JAR

```bash
./gradlew :examples:simple-rest:installDist
./examples/simple-rest/build/install/simple-rest/bin/simple-rest
```

The application loads `src/main/resources/config.properties` by default.
You can override individual values with system properties, for example:

```bash
./gradlew :examples:simple-rest:run -Dmicro-mcp.transport.port=9090
```

## Test

```bash
./gradlew :examples:simple-rest:test
```

## Files

* `io.micromcp.example.SimpleRestExample` — bootstraps both services.
* `io.micromcp.example.controller.UserController` — `@McpExpose` REST controller.
* `io.micromcp.example.api.*` — minimal fake JAX-RS annotations used by the controller.
* `config.properties` — default micro-mcp configuration.
