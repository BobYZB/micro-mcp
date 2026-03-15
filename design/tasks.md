# micro-mcp 任务拆分

## 总览

共 15 个任务，分 6 个阶段，按模块依赖顺序推进。

```
Phase 1（基础骨架）
  #1 Gradle 多模块结构          ← 无依赖，起点
  #2 core 核心领域模型          ← 依赖 #1
  #3 注解体系                   ← 依赖 #1
  #4 配置系统                   ← 依赖 #1
  #6 注解包扫描器               ← 依赖 #1

Phase 2（协议与传输）
  #5 MCP 协议层                 ← 依赖 #2 #3 #4 #6
  #7 传输层 API + SSE 传输      ← 依赖 #2 #3 #4 #6

Phase 3（REST 适配器）
  #8 REST 协议适配器            ← 依赖 #2 #3

Phase 4（组装与运行）
  #9 服务器组装层               ← 依赖 #5 #7 #8
  #10 standalone 独立进程       ← 依赖 #9
  #12 嵌入式 SDK                ← 依赖 #9

Phase 5（安全与扩展）
  #11 安全模块                  ← 依赖 #9
  #14 Stdio & WebSocket 传输    ← 依赖 #7

Phase 6（测试与验证）
  #13 单元测试 + 集成测试       ← 依赖 #10 #11 #12 #14
  #15 示例项目与端到端验证      ← 依赖 #13
```

---

## Phase 1 — 基础骨架

### Task #1 — 初始化 Gradle 多模块项目结构

**状态**: pending
**依赖**: 无（起点）

**目标**: 创建完整的 Gradle 多模块骨架，所有子模块可独立编译。

**子任务**:
- 创建根 `settings.gradle`，声明 14 个子模块
- 创建根 `build.gradle`，配置公共插件（java、Java 8 target）、公共依赖（slf4j-api）
- 为每个子模块创建 `build.gradle`，配置模块间依赖和第三方依赖

**子模块清单**:

| 模块名 | 用途 |
|---|---|
| `micro-mcp-core` | 核心领域模型、注解、SPI 定义 |
| `micro-mcp-config` | 配置加载 |
| `micro-mcp-scanner` | 包扫描器 |
| `micro-mcp-protocol` | MCP 协议实现 |
| `micro-mcp-transport-api` | 传输层抽象接口 |
| `micro-mcp-transport-sse` | SSE 传输实现 |
| `micro-mcp-transport-stdio` | Stdio 传输实现 |
| `micro-mcp-transport-websocket` | WebSocket 传输实现 |
| `micro-mcp-adapter-api` | 适配器层抽象接口 |
| `micro-mcp-adapter-rest` | REST 协议适配器 |
| `micro-mcp-security` | 安全模块 |
| `micro-mcp-server` | 服务器组装 |
| `micro-mcp-standalone` | 独立进程入口 |
| `micro-mcp-sdk` | 嵌入式 SDK |

**第三方依赖**:

| 依赖 | 版本 | 使用模块 |
|---|---|---|
| `com.google.code.gson:gson` | 2.10.1 | protocol |
| `org.slf4j:slf4j-api` | 1.7.36 | 全部 |
| `org.java-websocket:Java-WebSocket` | 1.5.4 | transport-websocket |
| `org.yaml:snakeyaml` | 1.33 | config |

**验收标准**: `./gradlew build`（跳过测试）全部子模块编译通过，无报错。

---

### Task #2 — 实现 core 核心领域模型与接口

**状态**: pending
**依赖**: #1
**模块**: `micro-mcp-core`
**包**: `io.micromcp.core`

**领域模型**:

```
ToolDefinition        name / description / inputSchema / invoker / tags
ResourceDefinition    uri / name / description / mimeType / reader
PromptDefinition      name / description / arguments / renderer
PromptArgument        name / description / required
JsonSchema            type / properties / required / description / enumValues / items
ToolResult            content(List<ContentItem>) / isError
ContentItem           type("text"|"image"|"resource") / text / mimeType / data / uri
ResourceContent       uri / mimeType / text / blob
PromptResult          description / messages(List<PromptMessage>)
PromptMessage         role("user"|"assistant") / content(ContentItem)
```

**函数式接口**:

```java
@FunctionalInterface ToolInvoker    invoke(Map<String,Object>) → ToolResult
@FunctionalInterface ResourceReader read(String uri) → ResourceContent
@FunctionalInterface PromptRenderer render(Map<String,String>) → PromptResult
```

**核心接口**:

```java
interface Lifecycle    start() / stop() / isRunning()
interface McpRegistry  registerTool/getTool/listTools
                       registerResource/getResource/listResources
                       registerPrompt/getPrompt/listPrompts
                       unregisterTool(name)
```

**异常类**: `McpException`、`ToolInvocationException`、`ResourceReadException`

**验收标准**: 所有模型可正常构建，接口定义完整，异常类继承关系正确。

---

### Task #3 — 实现注解体系

**状态**: pending
**依赖**: #1
**模块**: `micro-mcp-core`
**包**: `io.micromcp.core.annotation`

| 注解 | 目标 | 属性 | 用途 |
|---|---|---|---|
| `@McpToolSource` | 类 | `namespace` | 标记含 MCP 工具的类 |
| `@McpTool` | 方法 | `name` `description` `tags` | 标记方法为 MCP 工具 |
| `@McpParam` | 参数 | `name` `description` `required` `defaultValue` | 描述工具参数 |
| `@McpExpose` | 类 | — | 零代码自动暴露所有 REST 端点 |
| `@McpIgnore` | 方法 | — | 配合 @McpExpose 排除特定方法 |
| `@McpResourceSource` | 类 | — | 标记提供 MCP 资源的类 |
| `@McpResource` | 方法 | `uri` `name` `mimeType` | 标记资源读取方法 |
| `@McpPrompt` | 方法 | `name` `description` | 标记提示模板方法 |

**验收标准**: 注解可正常声明并通过反射读取，@McpExpose + @McpIgnore 组合语义清晰。

---

### Task #4 — 实现配置系统

**状态**: pending
**依赖**: #1
**模块**: `micro-mcp-config`
**包**: `io.micromcp.config`

**配置 POJO 层级**:

```
McpServerConfig
  ├── ServerConfig       name / version
  ├── TransportConfig    type / port / basePath / host
  ├── ScannerConfig      basePackages / recursive
  ├── SecurityConfig     enabled / auth(AuthConfig) / rateLimit(RateLimitConfig)
  │     ├── AuthConfig        type("apikey"|"jwt") / secret / keyStore
  │     └── RateLimitConfig   enabled / maxRequests / windowMs / keyStrategy
  └── List<AdapterConfig>  protocol / baseUrl / scanPackages / defaultHeaders
                            connectTimeout / readTimeout
```

**McpConfigLoader**:

```java
McpServerConfig load(String configPath)
McpServerConfig loadFromClasspath()          // 搜索 micro-mcp.yml → .yaml → .properties
McpServerConfig loadWithOverrides(base, systemProperties)
```

**加载优先级**（高覆盖低）:
1. 系统属性（`-Dmicro-mcp.transport.port=9090`）
2. YAML / properties 配置文件
3. 内置默认值

**默认值**:

| 配置项 | 默认值 |
|---|---|
| transport.type | sse |
| transport.port | 8080 |
| transport.basePath | /mcp |
| transport.host | 0.0.0.0 |
| scanner.recursive | true |
| security.enabled | false |

**验收标准**: YAML 文件正确解析，系统属性可覆盖对应字段，找不到配置文件时返回带默认值的配置对象。

---

### Task #6 — 实现注解包扫描器

**状态**: pending
**依赖**: #1
**模块**: `micro-mcp-scanner`
**包**: `io.micromcp.scanner`

**ClassScanner**:

```java
ScanResult scan(List<String> basePackages, boolean recursive)
ScanResult scan(List<String> basePackages, boolean recursive, ClassLoader classLoader)
```

**扫描逻辑**:
- `file:` 协议：递归遍历目录，将 `.class` 文件路径转换为类名
- `jar:` 协议：遍历 JAR 条目，匹配包前缀
- 使用 `Class.forName(name, false, classLoader)` 加载类（不触发静态初始化）
- 检查类上的注解，分类放入对应列表

**ScanResult**（���可变）:

```java
List<Class<?>> toolClasses      // @McpToolSource 或 @McpExpose 标注
List<Class<?>> resourceClasses  // @McpResourceSource 标注
List<Class<?>> promptClasses    // 含 @McpPrompt 方法的类
```

**验收标准**: 能正确扫描 exploded 目录和 JAR 包；recursive=false 时只扫描第一层；找不到注解的类不出现在结果中。

---

## Phase 2 — 协议与传输

### Task #5 — 实现 MCP 协议层

**状态**: pending
**依赖**: #2 #3 #4 #6
**模块**: `micro-mcp-protocol`
**包**: `io.micromcp.protocol`

**JSON-RPC 2.0 模型**:

```java
JsonRpcRequest   jsonrpc="2.0" / id / method / params
JsonRpcResponse  jsonrpc="2.0" / id / result / error
JsonRpcError     code / message / data
```

**标准错误码**:

| 常量 | 错误码 | 含义 |
|---|---|---|
| PARSE_ERROR | -32700 | JSON 解析错误 |
| INVALID_REQUEST | -32600 | 无效的 JSON-RPC 请求 |
| METHOD_NOT_FOUND | -32601 | 方法不存在 |
| INVALID_PARAMS | -32602 | 无效参数 |
| INTERNAL_ERROR | -32603 | 内部错误 |

**JsonRpcCodec**（基于 Gson）:

```java
JsonRpcRequest  decodeRequest(String json)
String          encodeResponse(JsonRpcResponse response)
String          encodeRequest(JsonRpcRequest request)
```

**McpProtocolHandler**:

```java
void             registerHandler(String method, MethodHandler handler)
JsonRpcResponse  handleRequest(JsonRpcRequest request)
```

**内置 Handler**:

| Method | Handler | 行为 |
|---|---|---|
| `initialize` | InitializeHandler | 返回 `protocolVersion: "2024-11-05"` + capabilities |
| `tools/list` | ToolsListHandler | 从 McpRegistry 返回工具列表 |
| `tools/call` | ToolsCallHandler | 调用指定工具，处理 ToolInvocationException |
| `resources/list` | ResourcesListHandler | 返回资源列表 |
| `resources/read` | ResourcesReadHandler | 读取指定 URI 资源 |
| `prompts/list` | PromptsListHandler | 返回提示模板列表 |
| `prompts/get` | PromptsGetHandler | 渲染并返回提示模板 |
| `ping` | PingHandler | 返回空 result `{}` |

**验收标准**: 合法请求返回正确响应；未知 method 返回 -32601；JSON 格式错误返回 -32700。

---

### Task #7 — 实现传输层抽象接口与 SSE 传输

**状态**: pending
**依赖**: #2 #3 #4 #6
**模块**: `micro-mcp-transport-api`, `micro-mcp-transport-sse`

**transport-api 接口**:

```java
interface McpTransport extends Lifecycle
    void   setMessageHandler(MessageHandler handler)
    void   sendMessage(String sessionId, String message)
    void   broadcast(String message)
    String getType()

@FunctionalInterface interface MessageHandler
    String onMessage(MessageContext context)

interface McpTransportFactory  // SPI
    String       getType()
    McpTransport create(TransportConfig config)
```

**SSE 传输实现** (`transport-sse`):

- 基于 `com.sun.net.httpserver.HttpServer`（JDK 内置）
- `GET {basePath}/sse`：建立 SSE 长连接，生成 sessionId，写入 `event: endpoint\ndata: ...` 初始事件
- `POST {basePath}/messages`：接收 JSON-RPC，调用 MessageHandler，通过对应 SSE 连接推送响应
- 会话管理：`ConcurrentHashMap<String, PrintWriter>` 维护连接
- `SseTransportFactory` 注册至 `META-INF/services/io.micromcp.transport.McpTransportFactory`

**验收标准**: SSE 客户端连接后可接收事件；POST 消息后响应通过 SSE 通道返回；断开连接时自动清理 session。

---

## Phase 3 — REST 适配器

### Task #8 — 实现 REST 协议适配器

**状态**: pending
**依赖**: #2 #3
**模块**: `micro-mcp-adapter-api`, `micro-mcp-adapter-rest`

**adapter-api 接口**:

```java
interface ProtocolAdapter extends Lifecycle
    String              getProtocol()
    List<ToolDefinition> discoverTools(AdapterConfig config)

interface ProtocolAdapterFactory  // SPI
    String          getProtocol()
    ProtocolAdapter create(AdapterConfig config)

interface DiscoveryStrategy
    String                       getName()
    List<RestEndpointDescriptor> discover(DiscoveryContext context)
```

**adapter-rest 核心组件**:

```
RestProtocolAdapter      整合扫描 + 注册工具
RestEndpointScanner      调用 DiscoveryStrategy，收集 RestEndpointDescriptor
RestToolInvoker          构造 HTTP 请求 → 执行 → 解析响应为 ToolResult
SimpleHttpClient         基于 HttpURLConnection，支持 GET/POST/PUT/DELETE/PATCH
AnnotationDiscoveryStrategy   扫描 @McpExpose / @McpTool 注解
OpenApiDiscoveryStrategy      HTTP 拉取 /v3/api-docs，解析 paths
```

**工具命名规则**:

| HTTP Method | 路径特征 | 生成工具名 |
|---|---|---|
| GET | 无路径参数 | `{resource}_list` |
| GET | 有路径参数 `{id}` | `{resource}_getById` |
| POST | 任意 | `{resource}_create` |
| PUT | 有路径参数 | `{resource}_updateById` |
| DELETE | 有路径参数 | `{resource}_deleteById` |
| PATCH | 有路径参数 | `{resource}_patchById` |

**请求体处理规则**:
- 简单对象（所有字段为原始类型/String，无嵌套）→ 展平为顶层工具参数
- 复杂/嵌套对象 → 包装为单个 `requestBody: object` 参数

**验收标准**: 注解扫描发现正确数量的工具；工具调用转发 HTTP 请求并返回正确结果；OpenAPI 解析至少支持基础的 paths/parameters/requestBody 字段。

---

## Phase 4 — 组装与运行

### Task #9 — 实现服务器组装层

**状态**: pending
**依赖**: #5 #7 #8
**模块**: `micro-mcp-server`
**包**: `io.micromcp.server`

**DefaultMcpRegistry**（McpRegistry 实现）:
- 使用 `ConcurrentHashMap` 存储 tool / resource / prompt
- `registerTool` 时若 name 重复则覆盖并打印 WARN 日志
- `unregisterTool` 时若不存在则静默忽略

**McpServer**（实现 Lifecycle）:

启动流程：
1. 通过 `ServiceLoader` 发现所有 `ProtocolAdapterFactory`，按配置实例化适配器
2. 调用 `adapter.discoverTools(config)` 将工具注册到 `McpRegistry`
3. 将 `McpProtocolHandler.handleRequest` 绑定为 `MessageHandler`
4. 调用 `transport.start()` 开始接受连接

**McpServerBuilder**（流式 API）:

```java
McpServerBuilder serverName(String name)
McpServerBuilder serverVersion(String version)
McpServerBuilder transport(McpTransport transport)
McpServerBuilder sseTransport(int port)
McpServerBuilder stdioTransport()
McpServerBuilder webSocketTransport(int port)
McpServerBuilder adapter(ProtocolAdapter adapter)
McpServerBuilder restAdapter(String baseUrl, String... scanPackages)
McpServerBuilder security(Consumer<SecurityBuilder> configurer)
McpServerBuilder config(McpServerConfig config)
McpServer        build()
```

**验收标准**: builder 链式调用 build() 后 server.start() 不抛异常；isRunning() 返回 true；stop() 后 isRunning() 返回 false。

---

### Task #10 — 实现 standalone 独立进程启动器

**状态**: pending
**依赖**: #9
**模块**: `micro-mcp-standalone`

**McpStandaloneMain.main()**:

```
解析 CLI 参数
  --config <path>      指定配置文件路径
  --transport stdio    强制使用 stdio 传输（覆盖配置文件）

加载配置
  1. 若指定 --config，加载该路径
  2. 否则 loadFromClasspath()

构建并启动
  McpServerBuilder → McpServer → server.start()

注册 shutdown hook
  Runtime.addShutdownHook(→ server.stop())
```

**Gradle 打包**: 配置 `application` 插件，设置 mainClass，生成可执行 JAR / distribution。

**验收标准**: `java -jar micro-mcp-standalone.jar --config micro-mcp.yml` 可正常启动并监听端口；Ctrl+C 时���雅停止。

---

### Task #12 — 实现嵌入式 SDK

**状态**: pending
**依赖**: #9
**模块**: `micro-mcp-sdk`

**MicroMcp**:

```java
static void       start()        // 零配置，读 classpath micro-mcp.yml，阻塞
static MicroMcpBuilder builder() // 编程式配置

void startAsync()  // 后台线程启动，不阻塞
void stop()        // 优雅停止
boolean isRunning()
McpServer getServer()
```

**MicroMcpBuilder**:

```java
MicroMcpBuilder scanPackages(String... packages)
MicroMcpBuilder port(int port)
MicroMcpBuilder transport(String type)  // "sse" | "stdio" | "websocket"
MicroMcpBuilder configFile(String path)
MicroMcp        build()
```

**验收标准**: `MicroMcp.start()` 可成功启动；`builder().port(9090).build().startAsync()` 不阻塞主线程；`stop()` 后端口释放。

---

## Phase 5 — 安全与扩展

### Task #11 — 实现安全模块

**状态**: pending
**依赖**: #9
**模块**: `micro-mcp-security`
**包**: `io.micromcp.security`

**认证 (authn)**:

```java
interface Authenticator
    SecurityContext authenticate(MessageContext context) throws AuthenticationException
    String          getType()

ApiKeyAuthenticator   // 从 header X-API-Key 提取，查 ApiKeyStore（文件/内存）
JwtAuthenticator      // 解析 Authorization: Bearer <token>，验签，提取 claims
```

**SecurityContext**: `principal / roles / claims / authenticatedAt`

**AuthenticationFilter**（order=100）:
- `initialize` 和 `ping` 方法跳过认证
- 认证失败返回错误码 `-32001`

**授权 (authz)**:

```java
interface Authorizer
    boolean authorize(SecurityContext ctx, String resource, String action)

RoleBasedAuthorizer  // 角色 → 工具名模式（支持 * 通配符）
AclAuthorizer        // 用户 → 允许工具名列表
```

**AuthorizationFilter**（order=200）:
- 拦截 `tools/call` 和 `resources/read`
- 拒绝时返回错误码 `-32002`

**速率限制 (ratelimit)**:

```java
interface RateLimiter
    boolean tryAcquire(String key)
    long    getRetryAfterMs(String key)
    void    reset(String key)

FixedWindowRateLimiter   // ConcurrentHashMap + AtomicInteger，固定时间窗口
SlidingWindowRateLimiter // ConcurrentLinkedDeque 时间戳队列，滑动窗口
```

**RateLimitKeyStrategy**: `BY_SESSION / BY_USER / BY_TOOL / COMBINED`

**RateLimitFilter**（order=300）:
- 超出限制返回错误码 `-32003`，附带 `retryAfterMs` 字段

**安全错误码**:

| 错误码 | 含义 |
|---|---|
| -32001 | 认证失败 |
| -32002 | 授权拒绝 |
| -32003 | 速率限制超出（附 retryAfterMs） |

**验收标准**: 无有效 API Key 时请求被拒绝；有效 Token 但无权限时返回 -32002；高频请求触发 -32003 并包含重试时间。

---

### Task #14 — 实现 Stdio 与 WebSocket 传输层

**状态**: pending
**依赖**: #7
**模块**: `micro-mcp-transport-stdio`, `micro-mcp-transport-websocket`

**StdioTransport**:
- 后台守护线程用 `BufferedReader` 从 `System.in` 逐行读取 JSON
- 调用 `MessageHandler.onMessage()`，将响应写入 `System.out`（加换行符）
- 日志写入 `System.err`（避免污染 stdout 协议通道）
- `stop()` 时中断读取线程
- `StdioTransportFactory` 注册至 SPI

**WebSocketTransport**（基于 Java-WebSocket）:
- `WebSocketServer` 子类，监听指定端口
- `onOpen`：生成 sessionId，存入 `ConcurrentHashMap<WebSocket, String>`
- `onMessage`：调用 `MessageHandler`，通过 `conn.send(response)` 返回
- `broadcast`：向所有已连接客户端发送
- `onClose` / `onError`：清理 session
- `WebSocketTransportFactory` 注册至 SPI

**验收标准**: Stdio 模式下 stdin 输入合法 JSON-RPC，stdout 输出正确响应；WebSocket 客户端可连接并完成 initialize 握手。

---

## Phase 6 — 测试与验证

### Task #13 — 编写单元测试与集成测试

**状态**: pending
**依赖**: #10 #11 #12 #14

**单元测试覆盖范围**:

| 模块 | 测试要点 |
|---|---|
| core | ToolDefinition 构建；JsonSchema 嵌套；ToolResult isError 标志 |
| protocol | JsonRpcCodec 编解码；McpProtocolHandler 路由；各 Handler 正常/异常路径 |
| config | YAML 解析；properties 解析；系统属性覆盖；默认值 |
| scanner | file: 协议扫描；jar: 协议扫描；recursive 开关；多注解类分类 |
| security | FixedWindowRateLimiter 窗口重置；SlidingWindowRateLimiter 精度；JWT 过期检测；ACL 权限匹配 |
| adapter-rest | 工具命名规则（6 种 HTTP Method）；请求体展平判断；路径参数替换 |

**集成测试**:

1. SSE 完整流程：启动内嵌服务器 → SSE 订阅 → POST initialize → tools/list → tools/call → 验证响应
2. REST 适配器：启动 Mock REST 服务 → micro-mcp 发现工具 → 调用工具 → 验证 HTTP 转发
3. 安全链：带/不带 API Key 访问 → 验证错误码；超频访问 → 验证 -32003
4. Stdio 端到端：进程内 PipedStream 模拟 stdin/stdout，发送多条 JSON-RPC

**验收标准**: 单元测试覆盖率 ≥ 80%；集成测试全部通过；无内存泄漏（session 清理验证）。

---

### Task #15 — 创建示例项目与端到端验证

**状态**: pending
**依赖**: #13

**示例子项目**:

```
examples/
  example-rest-service/    简单 REST 服务（JDK HttpServer）
                           提供 /api/users CRUD，标注 @McpExpose
  example-standalone/      micro-mcp.yml 配置文件示例
                           连接 example-rest-service
  example-sdk/             在 Java main() 中嵌入 MicroMcp
```

**验证脚本** (`examples/verify.sh`):

```bash
# 1. 建立 SSE 连接
# 2. 发送 initialize
# 3. 发送 tools/list，断言 users_list / users_getById 等工具存在
# 4. 发送 tools/call users_list，断言返回 JSON 内容
# 5. 发送 tools/call users_create，断言 HTTP POST 被正确转发
```

**验收标准**: `verify.sh` 执行全部步骤无报错；README 中的代码示例与实际 API 一致。

---

## 任务依赖关系矩阵

| 任务 | 依赖 | 被依赖 |
|---|---|---|
| #1 | — | #2 #3 #4 #6 |
| #2 | #1 | #5 #7 #8 #9 #11 |
| #3 | #1 | #5 #7 #8 |
| #4 | #1 | #5 #7 |
| #5 | #2 #3 #4 #6 | #9 |
| #6 | #1 | #5 #7 |
| #7 | #2 #3 #4 #6 | #9 #14 |
| #8 | #2 #3 | #9 |
| #9 | #5 #7 #8 | #10 #11 #12 |
| #10 | #9 | #13 |
| #11 | #9 | #13 |
| #12 | #9 | #13 |
| #13 | #10 #11 #12 #14 | #15 |
| #14 | #7 | #13 |
| #15 | #13 | — |
