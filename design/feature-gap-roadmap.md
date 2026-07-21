# Feature Gap Roadmap

This document tracks important unfinished product capabilities in priority order.
It is focused on feature and design completeness rather than low-level cleanup.

## Current State

The project has a working foundation: core MCP domain models, registry, JSON-RPC
handling, SSE / Streamable HTTP / Stdio transports, REST forwarding, annotation
types, package scanning, configuration, and passing unit tests. The core product
path is assembled:

1. scan application classes
2. discover REST endpoints, resources, and prompts
3. convert them into MCP registry entries
4. start a server from config or SDK code
5. expose those entries through current MCP transports with correct lifecycle,
   security baseline, and protocol behavior

Transports and adapters are now discovered through `ServiceLoader` SPI factories
(`McpTransportFactory`, `ProtocolAdapterFactory`), so the plugin architecture is
operational for the built-in implementations.

## Priority Definitions

- `P0`: required for the project to be usable as an MCP server framework.
- `P1`: required for correctness and broad framework compatibility.
- `P2`: required for production operation.
- `P3`: useful extensions after the core product path is stable.

## P0 Status

| ID | Status | Feature | Completion Standard |
| --- | --- | --- | --- |
| P0-1 | Completed | End-to-end scan/discover/convert/register/start pipeline | A server can scan packages, discover supported MCP elements, register them, and serve them without manual registry wiring. |
| P0-2 | Completed | Real REST annotation discovery | Discovery supports class and method paths, HTTP methods, parameter locations, request bodies, ignore rules, naming, and basic conflict behavior. |
| P0-3 | Completed | OpenAPI/Swagger discovery | A spec document can be converted into MCP tool definitions backed by REST invokers. |
| P0-4 | Completed | Standalone runnable entry | Users can start a server from a config file using a main class or packaged artifact. |
| P0-5 | Completed | Embedded SDK entry | Java users can create and start the server through a stable programmatic API. |
| P0-6 | Completed | Configuration system | Runtime config can define server metadata, transport, scanning, adapters, security, and timeouts. |
| P0-7 | Completed | Streamable HTTP transport | The server supports the current MCP HTTP transport model rather than only the legacy SSE pattern. |
| P0-8 | Completed | Stdio transport | The server can run over standard input/output for local MCP clients. |
| P0-9 | Completed | MCP initialization/version state machine | Protocol handling enforces initialize-before-use, negotiated protocol version, initialized notification, and server metadata. |
| P0-10 | Completed | Security baseline | Public transports have opt-in controls for bind address, origin validation, bearer auth, and safe defaults. |
| P0-11 | Completed | SPI factory plugin architecture | `McpTransportFactory` and `ProtocolAdapterFactory` are defined, implemented for all built-in transports and REST adapter, and registered via `META-INF/services`. Server and SDK use `TransportRegistry` / `AdapterRegistry` instead of hard-coded constructors. |

## P1 Status

| ID | Status | Feature | Completion Standard |
| --- | --- | --- | --- |
| P1-1 | Completed | Generate complete input schemas for discovered tools. | REST annotation and OpenAPI discovery populate `ToolDefinition.inputSchema`; protocol output serializes recursive JSON Schema fields including properties, required, enum, items, descriptions, and defaults. |
| P1-2 | Completed | Validate required arguments, defaults, and types before invocation. | `tools/call` validates arguments against `ToolDefinition.inputSchema`, applies schema defaults, rejects required/type/enum mismatches with `INVALID_PARAMS`, and does not invoke invalid calls. |
| P1-3 | Completed | Map REST requests correctly, including path/query/header/cookie/body parameters. | REST invocations encode path/query values, route header and cookie parameters to request headers, and build request bodies from only body arguments after consuming path/query/header/cookie values. |
| P1-4 | Completed | Use structured JSON serialization for request and response bodies. | REST invocations serialize request bodies with Gson instead of hand-built strings, preserve nested values and escaping, support non-flattened `body` payloads, and normalize JSON response bodies before returning text content. |
| P1-5 | Completed | Preserve REST response status, headers where useful, content type, and structured output. | HTTP responses preserve status code, content type, response headers, and parsed response body in `ToolResult.structuredContent`; protocol `tools/call` serializes `structuredContent` and content MIME types. |
| P1-6 | Completed | Support timeout, cancellation, and meaningful progress reporting. | REST invocations use configured HTTP connect/read timeouts, observe `InvocationContext` cancellation before and during request processing, and report deterministic progress milestones through the invocation reporter. |
| P1-7 | Completed | Discover and register resources and prompts from annotations. | Package scanning registers `@McpResourceSource` / `@McpResource` resources and `@McpPrompt` prompts into the MCP registry alongside tools; discovered resources can be read and discovered prompts can render with annotated arguments. |
| P1-8 | Completed | Validate prompt arguments and render prompt results consistently. | `prompts/list` exposes prompt arguments, `prompts/get` validates required arguments and argument object shape, coerces argument values to strings for renderers, serializes complete prompt content fields, and reports renderer failures as `INVALID_PARAMS`. |
| P1-9 | Completed | Support resource templates and subscriptions. | The registry supports resource template definitions, `resources/templates/list` returns registered templates, initialize advertises resource subscriptions, and `resources/subscribe` / `resources/unsubscribe` validate and track subscriptions for concrete or template-matched resource URIs. |
| P1-10 | Completed | Add pagination for list endpoints. | `tools/list`, `resources/list`, `resources/templates/list`, and `prompts/list` support stable offset cursors with `limit`, return `nextCursor` when more results remain, and reject invalid pagination parameters. |
| P1-11 | Completed | Emit list changed notifications. | Registry mutations notify listeners; the protocol advertises `listChanged` support and queues `notifications/tools/list_changed`, `notifications/resources/list_changed`, and `notifications/prompts/list_changed` messages for transport delivery. |
| P1-12 | Completed | Complete JSON-RPC 2.0 behavior, including notifications and batch handling. | Parsed notifications return no response, valid JSON-RPC batches decode and execute in order, batch responses omit notification results, server message handling encodes response arrays for batch requests, and invalid parse/request input still returns standard errors. |
| P1-13 | Completed | Define multi-service, multi-adapter, and duplicate-name conflict behavior. | Server discovery merges multiple configured scan packages and OpenAPI specs into one registry, but fails fast on duplicate discovered tool names, resource URIs, or prompt names so multi-source registration cannot silently overwrite MCP surfaces. |

## P1 Backlog

| ID | Feature |
| --- | --- |

## P2 Backlog

| ID | Feature |
| --- | --- |
| P2-1 | Improve session reliability, cleanup, and resource management. |
| P2-2 | Add downstream resilience controls such as retries, backoff, circuit breaking, and idempotency policy. |
| P2-3 | Add dynamic refresh and config reload support. |
| P2-4 | Add logs, metrics, and health endpoints. |
| P2-5 | Define credential propagation policy. |
| P2-6 | Add safety classification and human confirmation hooks for risky actions. |
| P2-7 | Support output schemas and structured content. |
| P2-8 | Add Gradle wrapper, publication metadata, and release packaging. |
| P2-9 | Add end-to-end examples and MCP Inspector validation. |

## P3 Backlog

| ID | Feature |
| --- | --- |
| P3-1 | WebSocket transport. |
| P3-2 | Completion support. |
| P3-3 | Runtime logging level control and client log notifications. |
| P3-4 | Sampling integration. |
| P3-5 | Elicitation integration. |
| P3-6 | Experimental task support. |

## Recommended Milestones

1. Complete the P0 product path so a user can configure, start, and call a real
   MCP server without manual registry code.
2. Complete P1 correctness work so generated MCP surfaces behave predictably.
3. Complete P2 production work for safe hosted operation.
4. Add P3 extension capabilities after the core protocol and transport surface
   is stable.
