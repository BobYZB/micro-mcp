# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

micro-mcp is a Java 8 framework that registers microservice endpoints as MCP (Model Context Protocol) tools with zero code changes. It implements MCP protocol (JSON-RPC 2.0) from scratch — no dependency on existing MCP Java SDKs. Plugin architecture uses Java SPI (`ServiceLoader`).

## Key Constraints

- Java 8 compatible, pure Java (no Spring)
- Gradle multi-module build
- Import specific classes, never use wildcard imports
- Use feature branches, never commit directly to main

## Development Workflow (MANDATORY)

Every task MUST follow this strict three-step process in order:

1. **Understand Requirements** — Read and fully understand the task requirements. Clarify ambiguities with the user before proceeding. Reference `design/spec.md` and `design/plan.md` for context.
2. **Write Test Cases First** — Based on the requirements, write complete test cases covering all scenarios (happy path, edge cases, error handling, boundary conditions) BEFORE writing any implementation code.
3. **Implement Code** — Only after test cases are written and reviewed, begin implementing the production code to make the tests pass.

Never skip or reorder these steps. Never write implementation code before test cases are complete.

## Architecture

Eight modules, all depending on `micro-mcp-core` at the bottom:

- **core** — Domain models (`ToolDefinition`, `ResourceDefinition`, `PromptDefinition`, `JsonSchema`, `ToolResult`), annotations (`@McpTool`, `@McpParam`, `@McpExpose`, etc.), interfaces (`McpRegistry`, `Lifecycle`, `ToolInvoker`)
- **protocol** — JSON-RPC 2.0 codec (`JsonRpcRequest/Response/Error`, `JsonRpcCodec` via Gson) and MCP method handlers (`McpProtocolHandler` routes to `InitializeHandler`, `ToolsListHandler`, `ToolsCallHandler`, etc.)
- **transport** — `McpTransport` interface + implementations: SSE (JDK `com.sun.net.httpserver`), Streamable HTTP, Stdio. Implementations are discovered via `McpTransportFactory` SPI.
- **adapter** — `ProtocolAdapter` interface + REST adapter: annotation-based endpoint discovery (`@McpTool`/`@McpParam`), `RestToolInvoker`, `SimpleHttpClient` (based on `HttpURLConnection`). REST adapter is discovered via `ProtocolAdapterFactory` SPI.
- **scanner** — `ClassScanner` (pure Java, supports `file:` and `jar:` protocols), `ScanResult`
- **config** — Runtime configuration (`McpServerConfig`, `McpConfigLoader`) supporting properties and JSON files.
- **server** — `McpServer` + `McpServerBuilder`, standalone CLI entry (`StandaloneMcpServer`)
- **sdk** — Embedded SDK entry (`MicroMcp`)

Dependency flow: `server → {protocol, transport, adapter, config, scanner} → core`; `sdk → server`

## Key Packages

- `io.micromcp.core` — domain models and interfaces
- `io.micromcp.core.annotation` — all annotations
- `io.micromcp.protocol` — JSON-RPC and MCP handlers
- `io.micromcp.transport` — transport layer
- `io.micromcp.adapter` / `io.micromcp.adapter.rest` — protocol adapters
- `io.micromcp.scanner` — classpath scanning
- `io.micromcp.server` — server assembly

## Third-Party Dependencies

- `gson:2.10.1` — JSON
- `slf4j-api:1.7.36` — logging facade
- `Java-WebSocket:1.5.4` — WebSocket transport (planned, not currently used)
- `snakeyaml:1.33` — YAML config (planned, not currently used)

## Design Documents

- `README.md` — Full design document with all module details
- `design/spec.md` — Functional requirements (FR-001 through FR-011)
- `design/plan.md` — Technical plan with data structures and interface definitions
