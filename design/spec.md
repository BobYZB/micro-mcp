# micro-mcp 功能需求规格说明书

## 1. 项目概述

micro-mcp 是一个 Java 框架，将微服务接口以零代码方式注册为 MCP (Model Context Protocol) 工具，让 AI 模型能够直接发现和调用微服务 API。框架自行实现 MCP 协议（JSON-RPC 2.0），支持多种传输层和微服务协议，第一版优先支持 REST API + SSE 传输。

### 1.1 核心约束

- Java 8 兼容，纯 Java（无 Spring 依赖）
- Gradle 多模块构建
- 自行实现 MCP 协议（不依赖现有 MCP Java SDK）
- SPI 插件架构，便于扩展

### 1.2 第三方依赖

| 依赖 | 版本 | 用途 |
|---|---|---|
| gson | 2.10.1 | JSON 解析 |
| slf4j-api | 1.7.36 | 日志门面 |
| Java-WebSocket | 1.5.4 | WebSocket 传输（已实现，实验性） |
| snakeyaml | 1.33 | YAML 配置解析（已实现） |
| JDK com.sun.net.httpserver | 内置 | SSE / Streamable HTTP 的 HTTP 服务器 |

---

## 2. 功能需求

### FR-001: 核心领域模型

**模块**: `micro-mcp-core`
**包**: `io.micromcp.core`

**需求描述**: 提供框架的核心领域模型、接口、注解和 SPI 定义。

**功能点**:

- FR-001.1: 定义 `ToolDefinition`（name, description, inputSchema, invoker），用于描述 MCP 工具
- FR-001.2: 定义 `ResourceDefinition`（uri, name, mimeType, reader），用于描述 MCP 资源
- FR-001.3: 定义 `PromptDefinition`，用于描述 MCP 提示模板
- FR-001.4: 定义 `JsonSchema`，用于描述工具参数的 JSON Schema
- FR-001.5: 定义 `ToolResult` / `ContentItem`，用于表示工具调用结果
- FR-001.6: 定义 `McpRegistry` 中央注册表接口，支持注册和查询 tools、resources、prompts
- FR-001.7: 定义 `Lifecycle` 生命周期接口（start / stop / isRunning）

**核心函数式接口**:

- `ToolInvoker`: 接收 `Map<String, Object>` 参数，返回 `ToolResult`，可抛出 `ToolInvocationException`
- `ResourceReader`: 接收 URI 字符串，返回 `ResourceContent`，可抛出 `ResourceReadException`
- `PromptRenderer`: 接收 `Map<String, String>` 参数，返回 `PromptResult`

---

### FR-002: 注解体系

**模块**: `micro-mcp-core`
**包**: `io.micromcp.core.annotation`

**需求描述**: 提供一套注解，支持零代码方式将微服务端点注册为 MCP 工具。

**功能点**:

| 编号 | 注解 | 目标 | 用途 |
|---|---|---|---|
| FR-002.1 | `@McpToolSource` | 类 | 标记包含 MCP 工具定义的类，可设置 namespace |
| FR-002.2 | `@McpTool` | 方法 | 标记方法为 MCP 工具，设置 name / description / tags |
| FR-002.3 | `@McpParam` | 参数 | 描述工具参数（name, description, required, defaultValue） |
| FR-002.4 | `@McpExpose` | 类 | 零代码注解：自动将类中所有 REST 端点转为 MCP 工具 |
| FR-002.5 | `@McpIgnore` | 方法 | 配合 `@McpExpose` 使用，排除特定方法 |
| FR-002.6 | `@McpResourceSource` | 类 | 标记提供 MCP 资源的类 |
| FR-002.7 | `@McpResource` | 方法 | 标记方法为 MCP 资源读取器 |
| FR-002.8 | `@McpPrompt` | 方法 | 标记方法为 MCP 提示模板 |

**验收标准**: 使用 `@McpExpose` 注解的类，其所有 REST 端点自动成为 MCP 工具；使用 `@McpIgnore` 可排除特定方法。

---

### FR-003: MCP 协议实现

**模块**: `micro-mcp-protocol`
**包**: `io.micromcp.protocol`

**需求描述**: 自行实现 MCP 协议的 JSON-RPC 2.0 层和 MCP 方法处理器。

**功能点**:

- FR-003.1: 实现 JSON-RPC 2.0 请求/响应/错误模型（`JsonRpcRequest`, `JsonRpcResponse`, `JsonRpcError`）
- FR-003.2: 实现 `JsonRpcCodec` 序列化/反序列化
- FR-003.3: 实现 `McpProtocolHandler` 核心路由器，将 JSON-RPC method 分发到对应 handler
- FR-003.4: 实现 `MethodHandler` 函数式接口

**内置 Handler**:

| 编号 | JSON-RPC Method | Handler | 功能 |
|---|---|---|---|
| FR-003.5 | `initialize` | `InitializeHandler` | 能力协商，返回 protocolVersion + capabilities |
| FR-003.6 | `tools/list` | `ToolsListHandler` | 列出所有注册的工具 |
| FR-003.7 | `tools/call` | `ToolsCallHandler` | 调用指定工具 |
| FR-003.8 | `resources/list` | `ResourcesListHandler` | 列出资源 |
| FR-003.9 | `resources/read` | `ResourcesReadHandler` | 读取资源 |
| FR-003.10 | `prompts/list` | `PromptsListHandler` | 列出提示模板 |
| FR-003.11 | `prompts/get` | `PromptsGetHandler` | 获取提示模板 |
| FR-003.12 | `ping` | `PingHandler` | 心跳 |

**标准错误码**: -32700（解析错误）、-32600（无效请求）、-32601（方法不存在）、-32602（无效参数）、-32603（内部错误）

---

### FR-004: 传输层

**模块**: `micro-mcp-transport`

**需求描述**: 提供传输层抽象接口和多种传输实现，通过 SPI 机制自动发现。

**功能点**:

- FR-004.1: 定义 `McpTransport` 接口（继承 `Lifecycle`），支持 `setMessageHandler`、`sendMessage`、`broadcast`、`getType`
- FR-004.2: 定义 `McpTransportFactory` SPI 接口，支持通过 `ServiceLoader` 自动发现传输实现

**SSE 传输**:

- FR-004.3: 基于 JDK 内置 `com.sun.net.httpserver` 实现
- FR-004.4: `GET <basePath>/sse` — SSE 事件流（客户端订阅）
- FR-004.5: `POST <basePath>/messages` — 客户端发送 JSON-RPC 消息
- FR-004.6: 响应通过 SSE 事件推送回客户端

**Streamable HTTP 传输**:

- FR-004.7: 基于 JDK 内置 `com.sun.net.httpserver` 实现
- FR-004.8: `POST <basePath>` — 接受 JSON-RPC 消息并返回 JSON 响应
- FR-004.9: `GET <basePath>` — 打开 SSE 流用于服务器主动推送

**Stdio 传输**:

- FR-004.10: 从 stdin 逐行读取 JSON-RPC 消息，响应写入 stdout
- FR-004.11: 适用于 Claude Desktop 等 CLI 客户端

**WebSocket 传输（已实现，实验性）**:

- FR-004.12: 基于 `Java-WebSocket` 库实现
- FR-004.13: 全双工通信
- 状态：`Experimental`。当前为自定义传输，session 可靠性、消息顺序、重连等尚未达到生产级别。

---

### FR-005: 协议适配器层

**模块**: `micro-mcp-adapter`

**需求描述**: 提供协议适配器抽象和 REST 适配器实现，将微服务端点转换为 MCP 工具。

**功能点**:

- FR-005.1: 定义 `ProtocolAdapter` 接口（继承 `Lifecycle`），支持 `getProtocol` 和 `discoverTools`
- FR-005.2: 定义 `ProtocolAdapterFactory` SPI 接口

**REST 适配器核心组件**:

- FR-005.3: `RestProtocolAdapter` — REST 协议适配器，发现端点并转换为 MCP 工具
- FR-005.4: `RestEndpointScanner` — 扫描 REST 端点，支持多种发现策略
- FR-005.5: `RestEndpointDescriptor` — REST 端点中间表示（httpMethod, path, parameters, requestBody）
- FR-005.6: `RestParameter` — 参数描述（name, type, location: PATH / QUERY / HEADER / COOKIE）
- FR-005.7: `RestToolInvoker` — 将 MCP 工具调用转换为 HTTP 请求并执行
- FR-005.8: `SimpleHttpClient` — 基于 `HttpURLConnection` 的轻量 HTTP 客户端

**发现策略**:

- FR-005.9: `AnnotationDiscoveryStrategy` — 扫描 `@McpExpose` / `@McpTool` 注解
- FR-005.10: `OpenApiDiscoveryStrategy` — 解析 OpenAPI / Swagger 文档

**工具命名规则**:

| HTTP Method | Path | 生成的工具名 |
|---|---|---|
| GET | /api/users | users_list |
| GET | /api/users/{id} | users_getById |
| POST | /api/users | users_create |
| PUT | /api/users/{id} | users_updateById |
| DELETE | /api/users/{id} | users_deleteById |

**请求体处理**:

- FR-005.11: 简单对象（扁平、仅原始类型字段）展平为顶层工具参数
- FR-005.12: 复杂/嵌套对象包装为单个 `requestBody` 参数

---

### FR-006: 安全基线 (`micro-mcp-transport`) 与方法级安全 (`micro-mcp-security`)

**模块**: `micro-mcp-transport`（传输层安全基线）；`micro-mcp-security`（方法级过滤器链）

**需求描述**: 传输层提供最小安全控制；`micro-mcp-security` 提供方法级认证、授权、速率限制过滤器链。

**传输层安全基线（Completed）**:

- FR-006.1: 绑定地址控制，默认 `127.0.0.1`
- FR-006.2: Bearer Token 认证（HTTP 传输）
- FR-006.3: CORS / Origin 校验
- FR-006.4: 统一安全开关 `security.enabled`

**方法级过滤器链（`micro-mcp-security`，Partial）**:

请求处理流程：`Transport → SecurityFilterChain → ProtocolHandler`

```
AuthenticationFilter (order=100)
    → AuthorizationFilter (order=200)
        → RateLimitFilter (order=300)
            → MethodHandler (实际处理)
```

**认证** (`authn`):

- FR-006.5: `Authenticator` 接口 — Implemented
- FR-006.6: `ApiKeyAuthenticator` — `Authorization: Bearer <key>` 或 `X-API-Key` — Implemented
- FR-006.7: `JwtAuthenticator` — Deferred
- FR-006.8: `AuthenticationFilter` — `initialize`、`notifications/initialized`、`ping` 免认证 — Implemented

**授权** (`authz`):

- FR-006.9: `Authorizer` 接口 — Implemented
- FR-006.10: `RoleBasedAuthorizer` — 基于角色的授权（角色 → 资源模式匹配）— Implemented
- FR-006.11: `AclAuthorizer` — 基于 ACL 的授权（用户 → 资源列表）— Implemented
- FR-006.12: `AuthorizationFilter` — 拦截 `tools/call` 和 `resources/read` — Implemented

**速率限制** (`ratelimit`):

- FR-006.13: `RateLimiter` 接口 — Implemented
- FR-006.14: `FixedWindowRateLimiter` — 固定窗口计数器 — Implemented
- FR-006.15: `SlidingWindowRateLimiter` — Deferred
- FR-006.16: `RateLimitFilter` — 安全过滤器 — Implemented
- FR-006.17: `RateLimitKeyStrategy` — 限流键策略：按会话 / 按用户 / 按工具 / 组合 — Implemented

已知缺口（Partial 原因）：
- `MicroMcp.Builder` 尚未把方法级安全配置传给 `McpServerBuilder`。
- `ApiKeyAuthenticator` header 查找大小写敏感。
- `FixedWindowRateLimiter` 不清理过期 key。
- Properties 格式无法表达 `apiKeys`、`rolePermissions`、`acl` 等复杂映射。

**安全错误码**:

| 错误码 | 含义 |
|---|---|
| -32001 | 认证失败 |
| -32002 | 授权拒绝 |
| -32003 | 速率限制超出（附带 retryAfterMs）|

---

### FR-007: 服务器组装

**模块**: `micro-mcp-server`

**需求描述**: 提供核心组装类，连接所有组件并管理生命周期。

**功能点**:

- FR-007.1: `McpServer` 实现 `Lifecycle` 接口，启动流程：运行协议适配器发现工具/资源 → 连接消息处理器到传输层 → 启动传输层接受连接
- FR-007.2: `McpServerBuilder` 流式构建 API，支持配置传输层、适配器、安全模块
- FR-007.3: 传输和适配器通过 `ServiceLoader` SPI 自动发现

---

### FR-008: 独立进程模式

**模块**: `micro-mcp-server`

**需求描述**: 提供独立进程启动器，支持命令行启动。

**功能点**:

- FR-008.1: `StandaloneMcpServer.main()` — 加载配置文件，构建服务器，注册 shutdown hook
- FR-008.2: 支持 CLI 参数：`<config.properties>`
- FR-008.3: `buildFromFile(String path)` / `buildFromProperties(Properties properties)` — 从配置文件或 Properties 构建服务器

> YAML 默认配置文件搜索计划后续支持。

---

### FR-009: 嵌入式 SDK 模式

**模块**: `micro-mcp-sdk`

**需求描述**: 提供嵌入式 SDK，作为用户单一依赖入口。

**功能点**:

- FR-009.1: `MicroMcp.builder()` — 编程式配置入口
- FR-009.2: `Builder.transport(...)` — 选择传输类型或传入自定义传输实例
- FR-009.3: `Builder.start()` — 构建并启动 `McpServer`
- FR-009.4: `McpServer.stop()` — 优雅停止

---

### FR-010: 配置系统

**模块**: `micro-mcp-config`

**需求描述**: 提供配置加载功能，支持 properties、JSON、YAML 格式。

**功能点**:

- FR-010.1: `McpServerConfig` — 根配置 POJO，包含 `Server`、`Transport`、`RestAdapter`、`Security` 等嵌套类
- FR-010.2: `McpConfigLoader` — 加载引擎，支持 properties / JSON / YAML + 反射式系统属性覆盖

**配置加载优先级**（高覆盖低）:

1. 系统属性（`-Dmicro-mcp.transport.port=9090`）
2. 配置文件（properties、JSON 或 YAML）
3. 内置默认值

**格式能力差异**:
- properties 适合简单键值配置。
- JSON/YAML 可以表达复杂的嵌套结构，例如 `security.apiKeys`、`security.rolePermissions`、`security.acl`。
- 复杂安全映射若使用 properties 需通过 Java API 或 JSON/YAML 配置。

---

### FR-011: 注解扫描器

**模块**: `micro-mcp-scanner`

**需求描述**: 提供纯 Java 实现的包扫描器，无第三方依赖。

**功能点**:

- FR-011.1: `ClassScanner` — 支持 `file:` 协议（开发时 exploded 目录）和 `jar:` 协议（生产环境 JAR 包）
- FR-011.2: 使用 `Class.forName(name, false, classLoader)` 避免触发静态初始化
- FR-011.3: `ScanResult` — 不可变的扫描结果（toolClasses, resourceClasses, promptClasses）

---

## 3. 模块依赖关系

```
              sdk ──> server
standalone ──> server
server ──> protocol, transport, adapter, config, scanner
protocol ──> core
transport ──> core
adapter ──> core
config ──> core
scanner ──> core
```

---

## 4. 实现阶段

| 阶段 | 内容 | 涉及模块 |
|---|---|---|
| Phase 1 | 基础骨架 | Gradle 结构、core、config、scanner |
| Phase 2 | 协议层 | protocol、transport（SSE / Streamable HTTP / Stdio） |
| Phase 3 | REST 适配器 | adapter |
| Phase 4 | 组装与运行 | server、sdk |
| Phase 5 | 安全与扩展 | security（Partial）、WebSocket（Experimental）、YAML（Implemented） |

| Phase 6 | 测试与验证 | 单元测试、集成测试、示例项目 |

---

## 5. 验证方式

1. 启动示例 REST 服务 + micro-mcp standalone
2. 使用 MCP Inspector 或 curl 连接 SSE 端点
3. 发送 `initialize` → `tools/list` → `tools/call` JSON-RPC 消息
4. 验证 REST API 被正确发现并可通过 MCP 调用
