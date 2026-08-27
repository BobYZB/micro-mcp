# Plan: micro-mcp 控制台化改造（类 Nacos 管理界面）

## Context

当前 micro-mcp 的 `McpServerBuilder`/`MicroMcp` 会在启动时把扫描到的所有 `@McpTool`/`@McpExpose` 接口自动注册并全部暴露给 MCP 客户端。这与期望的使用方式不一致：

- 希望以 **jar 包依赖** 形式引入框架，业务代码通过 **注解** 声明候选 MCP Tool；
- 这些 Tool 对应的是微服务内部的 HTTP 接口；
- 为了避免单个 MCP Server 暴露过多 Tool，MCP Server 节点应由控制台管理、可动态扩容；
- 需要独立的 **管理控制台**（类似 Nacos），支持：监控已注册/已启用的 Tool、手动创建 Tool（绑定远程 HTTP 接口）、监控 MCP Server 节点与业务服务健康。

因此，项目需要从“单机 SDK/Standalone”演进为 **Agent（业务微服务）+ Console（管理台）+ Node（无状态 MCP Server）** 三层架构。

---

## Key decisions（基于已澄清的需求）

1. **控制台与 MCP Server 解耦**：控制台是独立进程，可启动内置 MCP 节点，也接受外部节点注册。
2. **候选 Tool 由业务微服务上报**：引入 `micro-mcp-agent` 的业务服务在启动时扫描自身注解，把候选 Tool 注册到控制台。
3. **MCP Server 节点无状态**：节点启动后从控制台拉取已启用的 Tool 配置并暴露；不加载业务代码。
4. **微服务与节点都需要心跳/指标**：控制台聚合双方健康状态；v1 先实现直连心跳，通过 SPI 预留“从外部注册中心读取心跳”的扩展点。
5. **存储可插拔，v1 默认本地 JSON**：设计 `ConsoleStore` 接口，v1 提供 `JsonFileConsoleStore`；HA/多实例通过后续 DB/共享存储插件解决。
6. **前端纯 HTML/CSS/JS**：无构建步骤，符合“纯 Java、无 Spring、Jar 引入”约束。
7. **鉴权**：控制台、Agent、节点之间通过固定 Token（`Authorization: Bearer` 或 `X-Console-Token`）双向鉴权。

---

## Target architecture

```
┌─────────────────────────────────────────────────────────────────────────┐
│                         micro-mcp-console                               │
│  - 管理 HTTP API + 静态 Web UI                                           │
│  - 持久化 ConsoleStore（v1 JSON 文件）                                   │
│  - 聚合 Service / Node 心跳、Tool 候选、手动 Tool                         │
└──────────────┬──────────────────────────────┬───────────────────────────┘
               │ register candidates           │ register / poll config
               │ heartbeat                     │ heartbeat / metrics
┌──────────────▼──────────────┐  ┌─────────────▼──────────────────────────┐
│  Business microservice      │  │  Stateless MCP Server node(s)          │
│  (with micro-mcp-agent)     │  │  (micro-mcp-server console-mode)       │
│  - scan @McpTool/@McpExpose │  │  - poll enabled ToolDeployments        │
│  - report baseUrl + cand.   │  │  - expose tools via SSE/HTTP/stdio     │
│  - heartbeat                │  │  - heartbeat + per-tool metrics        │
└─────────────────────────────┘  └────────────────────────────────────────┘
```

---

## Module changes

### New: `micro-mcp-agent`
业务微服务引入的轻量模块。职责：
- 启动时扫描自身 classpath 的 `@McpToolSource`/`@McpExpose` 类，生成 `ToolCandidate`；
- 将“服务实例 + 候选 Tool 列表”注册到控制台；
- 定时心跳。

关键类（建议路径）：
- `io.micromcp.agent.AgentConfig`
- `io.micromcp.agent.McpAgent`（入口，实现 `Lifecycle`）
- `io.micromcp.agent.discovery.AnnotationCandidateProvider`
- `io.micromcp.agent.registry.ConsoleRegistrar`
- `io.micromcp.agent.heartbeat.HeartbeatTask`
- `io.micromcp.agent.heartbeat.HeartbeatSource`（SPI 接口，v1 实现 `DirectHeartbeatSource`）

依赖：`micro-mcp-core`, `micro-mcp-scanner`, `micro-mcp-adapter`, `gson`。

### New: `micro-mcp-console`
独立管理台。职责：
- 接收 Agent/Node 注册与心跳；
- 存储候选 Tool、手动 Tool、服务实例、节点实例；
- 为 Node 提供配置拉取接口；
- 提供管理 REST API 和纯前端 UI；
- 可启动内置 MCP 节点（可选）。

关键类：
- `io.micromcp.console.ConsoleConfig`
- `io.micromcp.console.ConsoleServer`（JDK `HttpServer`，监听独立端口，默认 `127.0.0.1:18848`，base `/console`）
- `io.micromcp.console.ConsoleLauncher`（`main`，带 `application` plugin 与 fatJar）
- `io.micromcp.console.store.ConsoleStore`（interface）
- `io.micromcp.console.store.JsonFileConsoleStore`
- `io.micromcp.console.state.ConsoleState`
- `io.micromcp.console.state.ServiceInstance`
- `io.micromcp.console.state.NodeInstance`
- `io.micromcp.console.state.ToolCandidate`
- `io.micromcp.console.state.ToolDeployment`
- API handlers：`io.micromcp.console.api.AgentApiHandler`, `NodeApiHandler`, `ToolApiHandler`, `ManualToolApiHandler`, `MetricsApiHandler`, `HealthApiHandler`, `StaticResourceHandler`
- 前端：`micro-mcp-console/src/main/resources/console-web/{index.html,assets/app.js,assets/styles.css}`

依赖：`micro-mcp-core`, `micro-mcp-server`（用于启动内置节点）, `micro-mcp-transport`（复用 `HttpSecurity`）, `micro-mcp-config`, `gson`。

### Modify: `micro-mcp-core`
新增跨模块共享的监控与部署模型（保持无业务逻辑）：
- `io.micromcp.core.metrics.McpMetrics`
- `io.micromcp.core.metrics.ToolMetrics` / `ToolMetricsSnapshot`
- `io.micromcp.core.metrics.ServerMetricsSnapshot`
- `io.micromcp.core.deployment.ToolCandidate`
- `io.micromcp.core.deployment.ToolDeployment`
- `io.micromcp.core.deployment.HttpParameterLocation`
- `io.micromcp.core.deployment.HttpParameterSpec`
- `io.micromcp.core.deployment.HttpRequestBodySpec`

（注：部分 DTO 在 `micro-mcp-console.state` 与 `micro-mcp-core.deployment` 之间可能重复，推荐核心只放最基础的传输模型，控制台扩展自己的视图对象。）

### Modify: `micro-mcp-adapter`
将“从 endpoint 描述创建 ToolDefinition”抽离为公共工厂，供 Node 在拉取配置后重建 Tool：
- 新增 `io.micromcp.adapter.rest.RestToolFactory.createTool(...)`
- 确保 `RestEndpointDescriptor`, `RestParameter`, `RestRequestBody`, `ParameterLocation` 可完整序列化/反序列化或映射到 `ToolDeployment`。
- `RestToolInvoker` 已持有 `descriptor`（`getDescriptor()`），Node 侧重建时直接使用。

### Modify: `micro-mcp-server`
新增“控制台模式”：
- `io.micromcp.server.ConsoleClientConfig`
- `io.micromcp.server.poll.ConsolePoller`：定时 `GET /console/v1/node/config` 拉取 `ToolDeployment[]`，diff 后更新 `McpRegistry`。
- `io.micromcp.server.heartbeat.NodeHeartbeatTask`：向控制台发送心跳与指标。
- `McpServerBuilder`：增加 `.consoleMode(ConsoleClientConfig)`；在控制台模式下跳过 classpath 扫描与 OpenAPI 扫描，只保留 transport 与协议栈。
- `StandaloneMcpServer.buildFromConfig`：当配置中存在 `console.enabled=true` 时进入控制台模式。

同时增强监控：
- `AbstractProtocolHandler` 注入 `McpMetrics`，在 `tools/call` 记录调用次数、延迟、错误。
- `McpServer` 暴露 `getMetrics()`, `getStartedAtMillis()`。

### Modify: `micro-mcp-transport`
- 新增 `io.micromcp.transport.TransportStatsProvider` 与 `TransportStats`，`SseTransport`/`StreamableHttpTransport` 实现，用于节点向控制台上报连接数/消息数。

### Modify: `micro-mcp-config`
- `McpServerConfig` 新增 `Console` 与 `Agent` 配置段；
- `McpConfigLoader` 增加对应 properties/JSON/YAML key 映射；
- 新增 `io.micromcp.config.AgentConfig` / `ConsoleConfig` / `NodeConfig`（或合并到 `McpServerConfig` 内部类）。

### Modify: `micro-mcp-sdk`
- 保留现有嵌入式用法；
- 新增 `MicroMcp.Builder.agentMode(...)` 或推荐直接使用 `McpAgent.builder()`。

---

## Data model（控制台侧）

### `ServiceInstance`
- `id`, `name`, `baseUrl`, `status` (UP/DOWN), `lastHeartbeatAt`, `metadata`

### `ToolCandidate`
- `name`（唯一键）
- `description`, `tags`, `inputSchema`（`JsonSchema` 的 JSON 表示）
- `serviceId`（来源微服务）
- `origin`: `ANNOTATION` / `MANUAL`
- `sourceDetail`（如类名#方法名）
- `enabled`（是否已暴露给节点）
- `createdAt`, `updatedAt`

### `ToolDeployment`（下发给节点的可执行配置）
- `name`, `description`, `tags`
- `httpMethod`, `baseUrl`, `path`
- `parameters[]`：`{name, location, type, required, defaultValue, description}`
- `requestBody`：`{contentType, required, flatten, schemaJson}`
- `defaultHeaders`, `connectTimeoutMs`, `readTimeoutMs`

### `NodeInstance`
- `id`, `name`, `transportType`, `transportAddress`, `status`, `lastHeartbeatAt`
- `metricsSnapshot`（最近上报）

### `ConsoleState`
- `services`, `candidates`, `manualTools`, `nodes`

---

## Key workflows

### 1. 业务微服务启动（Agent）
1. `McpAgent.start()` 使用 `ClassScanner` + `RestProtocolAdapter` 扫描候选 Tool；
2. 对每个 `ToolDefinition`（来自 `RestToolInvoker.getDescriptor()`）生成 `ToolCandidate`；
3. `POST /console/v1/agent/register` 上报 `serviceName`, `baseUrl`, `candidates[]`；
4. 启动定时心跳 `POST /console/v1/agent/heartbeat/{serviceId}`。

### 2. 外部/内置 MCP Server 节点启动
1. 读取 `console.url` + `console.token`；
2. `GET /console/v1/node/config?token=...` 拉取当前 `enabled=true` 的 `ToolDeployment[]`；
3. 对每个 deployment 用 `RestToolFactory.createTool(...)` 构建 `ToolDefinition` 并注册到 `DefaultMcpRegistry`；
4. 启动 transport；
5. `POST /console/v1/node/register` 注册自身；
6. 启动 `ConsolePoller`（默认 5s）重新拉取配置并 diff 更新；
7. 启动 `NodeHeartbeatTask` 上报心跳 + 指标。

### 3. 控制台启用/禁用候选 Tool
1. UI/Admin API 修改 `ToolCandidate.enabled`；
2. 控制台持久化 `ConsoleState`；
3. 节点下一次轮询时拉取新的 deployment 集合，add/remove registry 中的 Tool；
4. 已连接 MCP 客户端通过新的 `tools/list` 即可看到变化（push 通知待现有 P1-11 完成后自动生效）。

### 4. 手动创建 Tool
1. UI 表单 → `POST /console/v1/tools`；
2. 控制台保存为 `origin=MANUAL` 的 `ToolCandidate` 与 `ToolDeployment`；
3. 标记 `enabled=true` 后，节点自动拉取并暴露；
4. 支持 `POST /console/v1/tools/{name}/test` 直接调用底层 invoker 测试。

### 5. 心跳与健康
- Agent/Node 心跳同时更新 `lastHeartbeatAt`；超过阈值（如 15s）未心跳则标记 DOWN。
- 控制台 Health API 聚合：
  - 服务状态（来自 Agent 心跳或外部 `HeartbeatSource` SPI）；
  - 节点状态（来自 Node 心跳）；
  - 各 Tool 调用指标（来自 Node 心跳上报）。

---

## Console API（v1）

所有 API 以 `/console/v1` 为前缀；静态页面在 `/console/`。

| Method + Path | 说明 |
|---|---|
| `POST /agent/register` | 微服务注册 + 上报候选 Tool |
| `POST /agent/heartbeat/{serviceId}` | 微服务心跳 |
| `GET  /node/config` | 节点拉取 ToolDeployment 列表 |
| `POST /node/register` | 节点注册 |
| `POST /node/heartbeat/{nodeId}` | 节点心跳 + 指标 |
| `GET  /server/status` | 控制台自身状态摘要 |
| `GET  /services` / `GET /services/{id}` | 服务实例列表/详情 |
| `GET  /nodes` / `GET /nodes/{id}` | 节点列表/详情 |
| `GET  /tools` / `GET /tools/{name}` | Tool 列表/详情 |
| `POST /tools` | 手动创建 Tool |
| `PUT  /tools/{name}` | 更新手动 Tool |
| `DELETE /tools/{name}` | 删除手动 Tool |
| `POST /tools/{name}/enable` / `/disable` | 启用/禁用 Tool |
| `POST /tools/{name}/test` | 测试调用 |
| `GET  /metrics/tools` / `/metrics/nodes` / `/metrics/server` | 指标 |
| `GET  /health` | 聚合健康 |

错误统一返回 `{"error":"...","status":nnn}`；401 由复用的 `HttpSecurity` 产生。

---

## Security

- 复用 `io.micromcp.transport.http.HttpSecurity` 做 Bearer Token + CORS + OPTIONS。
- `ConsoleConfig.bearerToken` / `allowedOrigins`。
- Agent/Node 在请求头中携带 `Authorization: Bearer <token>`；控制台拒绝无 token 请求。
- 节点与控制台、Agent 与控制台使用同一 token（后续可拆分 `agent.token` / `node.token`）。

---

## Storage & HA

- `ConsoleStore` 接口：
  ```java
  ConsoleState load();
  void save(ConsoleState state);
  Lock readLock(); // 可选，供多控制台实例协调
  ```
- `JsonFileConsoleStore`：
  - 文件路径可配置（`console.dataDir/console.stateFile`），默认 `./micro-mcp-data/state.json`；
  - 写时先写临时文件再 `rename`，保证原子性；
  - 使用 `FileChannel.lock()` 做进程级互斥，以支持多控制台实例共享同一份文件（需要共享存储）。
- 后续插件：`JdbcConsoleStore`、`RedisConsoleStore` 等。

---

## Frontend

纯 HTML/CSS/JS，无构建。

页面：
1. **Dashboard** — 服务数、节点数、已启用 Tool 数、总调用量、错误数、平均延迟、健康状态卡片。
2. **Tool 管理** — 候选 Tool 列表（Enable/Disable）、已启用 Tool 列表、手动 Tool 创建/编辑表单、测试调用弹窗。
3. **服务管理** — 已注册微服务列表、心跳时间、候选 Tool 来源。
4. **节点管理** — MCP Server 节点列表、transport 地址、状态、metrics、启停按钮（仅内置节点）。

技术细节：
- `app.js` 使用 `fetch`，token 保存在 `sessionStorage`；
- 每 5s 轮询 dashboard/metrics；
- hash 路由：`#/dashboard`, `#/tools`, `#/services`, `#/nodes`。

---

## Testing strategy（测试先行）

按 CLAUDE.md 要求，先写测试再写实现。核心测试：

- **Agent**：`AnnotationCandidateProviderTest`（扫描 fixture 类生成正确 candidate）、`ConsoleRegistrarTest`（HTTP mock 控制台注册）。
- **Console store**：`JsonFileConsoleStoreTest`（读写、原子性、并发保存、重启恢复）。
- **Console API**：使用真实 `ConsoleServer` + `HttpURLConnection` 客户端：
  - agent 注册、节点注册、拉取 config；
  - enable/disable Tool 后节点 registry 变化；
  - 手动 Tool CRUD + 测试调用；
  - 鉴权失败。
- **Server console mode**：`ConsoleModeMcpServerTest` 用 stub 控制台返回 deployment，验证 `tools/list`/`tools/call`。
- **Metrics**：`McpMetricsTest`, `ToolsCallMetricsTest`。
- **Transport stats**：`SseTransportStatsTest`, `StreamableHttpTransportStatsTest`。
- **End-to-end**：启动 console → 启动 agent fixture 服务 → 启动 node → 用 MCP client 调用 Tool。

Fixture：
- `io.micromcp.agent.testfixture.UserService`（`@McpToolSource`/`@McpTool`）
- `io.micromcp.console.testutil.StubDownstreamServer`（JDK HttpServer）

---

## Phased delivery

### Phase 0 — 基础改造（无控制台）
- `micro-mcp-core`：新增 metrics 类与 deployment DTOs。
- `micro-mcp-adapter`：新增 `RestToolFactory`。
- `micro-mcp-protocol`：`AbstractProtocolHandler` 注入 metrics 并记录 tool 调用。
- `micro-mcp-transport`：`TransportStatsProvider` + SSE/StreamableHttp 实现。
- `micro-mcp-server`：暴露 metrics/getters。

### Phase 1 — Agent 模块
- 新增 `micro-mcp-agent`；
- 实现注解扫描 → `ToolCandidate`；
- 实现控制台注册与心跳客户端；
- 写 agent 测试。

### Phase 2 — Console 骨架
- 新增 `micro-mcp-console`；
- `ConsoleServer`, `ConsoleStore`, `JsonFileConsoleStore`；
- Agent 注册/心跳 API；
- 静态 UI 壳子；
- fatJar 与 `ConsoleLauncher`。

### Phase 3 — Node 控制台模式
- `micro-mcp-server` 控制台模式 + `ConsolePoller`；
- 节点注册/心跳/拉取 config；
- 控制台下发 deployment 给节点；
- end-to-end：agent 注册 → 节点拉取 → MCP client 调用。

### Phase 4 — 手动 Tool 与 UI
- 手动 Tool CRUD API；
- 手动 Tool 表单与测试调用；
- 候选 Tool enable/disable UI。

### Phase 5 — 监控与文档
- Dashboard 指标与节点/服务健康页；
- 外部注册中心 `HeartbeatSource` SPI 设计（不实现具体插件）；
- 新增 `examples/console-demo`；
- 更新 `design/spec.md` 与 `design/plan.md`。

---

## Critical files to modify / create

### Create
- `micro-mcp-agent/src/main/java/io/micromcp/agent/AgentConfig.java`
- `micro-mcp-agent/src/main/java/io/micromcp/agent/McpAgent.java`
- `micro-mcp-agent/src/main/java/io/micromcp/agent/discovery/AnnotationCandidateProvider.java`
- `micro-mcp-agent/src/main/java/io/micromcp/agent/registry/ConsoleRegistrar.java`
- `micro-mcp-agent/src/main/java/io/micromcp/agent/heartbeat/HeartbeatTask.java`
- `micro-mcp-agent/src/main/java/io/micromcp/agent/heartbeat/HeartbeatSource.java`
- `micro-mcp-console/src/main/java/io/micromcp/console/ConsoleConfig.java`
- `micro-mcp-console/src/main/java/io/micromcp/console/ConsoleServer.java`
- `micro-mcp-console/src/main/java/io/micromcp/console/ConsoleLauncher.java`
- `micro-mcp-console/src/main/java/io/micromcp/console/store/ConsoleStore.java`
- `micro-mcp-console/src/main/java/io/micromcp/console/store/JsonFileConsoleStore.java`
- `micro-mcp-console/src/main/java/io/micromcp/console/state/ConsoleState.java`
- `micro-mcp-console/src/main/java/io/micromcp/console/state/ServiceInstance.java`
- `micro-mcp-console/src/main/java/io/micromcp/console/state/NodeInstance.java`
- `micro-mcp-console/src/main/java/io/micromcp/console/state/ToolCandidate.java`
- `micro-mcp-console/src/main/java/io/micromcp/console/state/ToolDeployment.java`
- `micro-mcp-console/src/main/resources/console-web/index.html`
- `micro-mcp-console/src/main/resources/console-web/assets/app.js`
- `micro-mcp-console/src/main/resources/console-web/assets/styles.css`
- `micro-mcp-server/src/main/java/io/micromcp/server/ConsoleClientConfig.java`
- `micro-mcp-server/src/main/java/io/micromcp/server/poll/ConsolePoller.java`
- `micro-mcp-server/src/main/java/io/micromcp/server/heartbeat/NodeHeartbeatTask.java`

### Modify
- `micro-mcp-core/src/main/java/io/micromcp/core/metrics/McpMetrics.java`（新建包）
- `micro-mcp-protocol/src/main/java/io/micromcp/protocol/AbstractProtocolHandler.java`
- `micro-mcp-adapter/src/main/java/io/micromcp/adapter/rest/RestToolFactory.java`
- `micro-mcp-server/src/main/java/io/micromcp/server/McpServerBuilder.java`
- `micro-mcp-server/src/main/java/io/micromcp/server/McpServer.java`
- `micro-mcp-server/src/main/java/io/micromcp/server/StandaloneMcpServer.java`
- `micro-mcp-transport/src/main/java/io/micromcp/transport/sse/SseTransport.java`
- `micro-mcp-transport/src/main/java/io/micromcp/transport/streamablehttp/StreamableHttpTransport.java`
- `micro-mcp-config/src/main/java/io/micromcp/config/McpServerConfig.java`
- `micro-mcp-config/src/main/java/io/micromcp/config/McpConfigLoader.java`
- `micro-mcp-sdk/src/main/java/io/micromcp/sdk/MicroMcp.java`（可选新增 agent 入口）

---

## Risks & follow-ups

1. **HA 与 JSON 文件**：v1 默认 JSON 文件不支持多实例强一致；HA 需要外部共享存储或后续 DB 插件。计划在 UI/文档中明确说明。
2. **外部注册中心集成**：v1 只定义 SPI 与直连心跳，Nacos/Consul/Eureka 插件作为后续迭代。
3. **配置下发延迟**：v1 采用节点轮询，变更在 `pollInterval` 内生效；未来可加 WebSocket/SSE 推送。
4. **推送通知**：现有 `ListChangedListener` 已能触发 `notifications/tools/list_changed`，但 P1-11 显示通知未真正发送；不影响功能，仅影响客户端实时感知，需在文档中说明。
5. **业务 jar 引入方式**：Agent 需要与业务服务同 classpath；需给出 Maven/Gradle 依赖示例。
