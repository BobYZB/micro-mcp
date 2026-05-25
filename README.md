# micro-mcp 设计文档

## Context

micro-mcp 是一个 Java 框架，目标是将微服务接口以零代码方式注册为 MCP (Model Context Protocol) 工具，让 AI 模型能够直接发现和调用微服务 API。框架自行实现 MCP 协议（JSON-RPC 2.0），支持多种传输层和微服务协议，第一版优先支持 REST API + SSE 传输。

## 核心约束

- Java 21 兼容，纯 Java（无 Spring）
- Gradle 多模块构建
- 自行实现 MCP 协议（不依赖现有 MCP Java SDK）
- SPI 插件架构，便于扩展

---

## 1. Gradle 多模块结构

```
micro-mcp/
├── settings.gradle
├── build.gradle                          # 根构建：共享配置，Java 21 target
├── micro-mcp-core/                       # 核心领域模型、接口、注解、SPI
├── micro-mcp-protocol/                   # MCP 协议（JSON-RPC 2.0）实现
├── micro-mcp-transport-api/              # 传输层抽象（仅接口）
├── micro-mcp-transport-sse/              # SSE 传输实现
├── micro-mcp-transport-stdio/            # Stdio 传输实现
├── micro-mcp-transport-websocket/        # WebSocket 传输实现
├── micro-mcp-adapter-api/               # 协议适配器抽象（仅接口）
├── micro-mcp-adapter-rest/              # REST API -> MCP 工具适配器
├── micro-mcp-security/                  # 认证、授权、速率限制
├── micro-mcp-config/                    # 配置加载（YAML/properties）
├── micro-mcp-scanner/                   # 注解扫描和发现引擎
├── micro-mcp-server/                    # 服务器组装：连接所有组件
├── micro-mcp-standalone/                # 独立进程启动器（main class）
└── micro-mcp-sdk/                       # 嵌入式 SDK（用户单一依赖入口）
```

模块依赖关系：
```
standalone / sdk ──> server
server ──> protocol, transport-api, adapter-api, security, config, scanner
protocol ──> core
transport-api ──> core
transport-{sse,stdio,websocket} ──> transport-api
adapter-api ──> core
adapter-rest ──> adapter-api
security ──> core
config ──> core
scanner ──> core
```

第三方依赖（均 Java 21 兼容）：
- `gson:2.10.1` — JSON 解析
- `slf4j-api:1.7.36` — 日志门面
- `Java-WebSocket:1.5.4` — WebSocket 传输
- `snakeyaml:1.33` — YAML 配置解析
- JDK 内置 `com.sun.net.httpserver` — SSE 的 HTTP 服务器

---

## 2. 核心领域模型 (`micro-mcp-core`)

包：`io.micromcp.core`

### 关键类

- `ToolDefinition` — MCP 工具定义（name, description, inputSchema, invoker）
- `ResourceDefinition` — MCP 资源定义（uri, name, mimeType, reader）
- `PromptDefinition` — MCP 提示模板定义
- `JsonSchema` — JSON Schema 表示，用于描述工具参数
- `ToolResult` / `ContentItem` — 工具调用结果
- `McpRegistry` — 中央注册表接口（注册/查询 tools, resources, prompts）
- `Lifecycle` — 生命周期接口（start/stop/isRunning）

### 核心函数式接口

```java
@FunctionalInterface
public interface ToolInvoker {
    ToolResult invoke(Map<String, Object> arguments) throws ToolInvocationException;
}

@FunctionalInterface
public interface ResourceReader {
    ResourceContent read(String uri) throws ResourceReadException;
}

@FunctionalInterface
public interface PromptRenderer {
    PromptResult render(Map<String, String> arguments);
}
```

---

## 3. 注解设计 (`io.micromcp.core.annotation`)

| 注解 | 目标 | 用途 |
|---|---|---|
| `@McpToolSource` | 类 | 标记包含 MCP 工具定义的类，可设置 namespace |
| `@McpTool` | 方法 | 标记方法为 MCP 工具，设置 name/description/tags |
| `@McpParam` | 参数 | 描述工具参数（name, description, required, defaultValue） |
| `@McpExpose` | 类 | 零代码注解：自动将类中所有 REST 端点转为 MCP 工具 |
| `@McpIgnore` | 方法 | 配合 `@McpExpose` 使用，排除特定方法 |
| `@McpResourceSource` | 类 | 标记提供 MCP 资源的类 |
| `@McpResource` | 方法 | 标记方法为 MCP 资源读取器 |
| `@McpPrompt` | 方法 | 标记方法为 MCP 提示模板 |

零代码使用示例：
```java
@McpExpose  // 只需加这一个注解，所有 REST 端点自动成为 MCP 工具
public class UserController {
    @GET @Path("/users/{id}")
    public User getUser(@PathParam("id") String id) { ... }

    @McpIgnore  // 排除此端点
    @DELETE @Path("/users/{id}")
    public void deleteUser(@PathParam("id") String id) { ... }
}
```

---

## 4. MCP 协议实现 (`micro-mcp-protocol`)

包：`io.micromcp.protocol`

### JSON-RPC 2.0 层
- `JsonRpcRequest` — 请求模型（jsonrpc, id, method, params）
- `JsonRpcResponse` — 响应模型（jsonrpc, id, result, error）
- `JsonRpcError` — 错误模型（标准错误码：-32700/-32600/-32601/-32602/-32603）
- `JsonRpcCodec` — 序列化/反序列化

### MCP 协议处理器
- `McpProtocolHandler` — 核心路由器，将 JSON-RPC method 分发到对应 handler
- `MethodHandler` — 函数式接口，处理单个 JSON-RPC 方法

内置 handler：
| JSON-RPC Method | Handler | 功能 |
|---|---|---|
| `initialize` | `InitializeHandler` | 能力协商，返回 protocolVersion + capabilities |
| `tools/list` | `ToolsListHandler` | 列出所有注册的工具 |
| `tools/call` | `ToolsCallHandler` | 调用指定工具 |
| `resources/list` | `ResourcesListHandler` | 列出资源 |
| `resources/read` | `ResourcesReadHandler` | 读取资源 |
| `prompts/list` | `PromptsListHandler` | 列出提示模板 |
| `prompts/get` | `PromptsGetHandler` | 获取提示模板 |
| `ping` | `PingHandler` | 心跳 |

---

## 5. 传输层 (`micro-mcp-transport-*`)

### 抽象接口 (`transport-api`)

```java
public interface McpTransport extends Lifecycle {
    void setMessageHandler(MessageHandler handler);
    void sendMessage(String sessionId, String message);
    void broadcast(String message);
    String getType();
}

public interface McpTransportFactory {  // SPI 发现
    String getType();
    McpTransport create(TransportConfig config);
}
```

### SSE 传输 (`transport-sse`)
- 基于 JDK 内置 `com.sun.net.httpserver`
- `GET /sse` — SSE 事件流（客户端订阅）
- `POST /messages` — 客户端发送 JSON-RPC 消息
- 响应通过 SSE 事件推送回客户端

### Stdio 传输 (`transport-stdio`)
- 从 stdin 逐行读取 JSON-RPC 消息，响应写入 stdout
- 适用于 Claude Desktop 等 CLI 客户端

### WebSocket 传输 (`transport-websocket`)
- 基于 `Java-WebSocket` 库
- 全双工通信

---

## 6. 协议适配器层 (`micro-mcp-adapter-*`)

### 抽象接口 (`adapter-api`)

```java
public interface ProtocolAdapter extends Lifecycle {
    String getProtocol();
    List<ToolDefinition> discoverTools(AdapterConfig config);
}

public interface ProtocolAdapterFactory {  // SPI 发现
    String getProtocol();
    ProtocolAdapter create(AdapterConfig config);
}
```

---

## 7. REST 适配器 (`micro-mcp-adapter-rest`)

### 核心组件

- `RestProtocolAdapter` — REST 协议适配器，发现端点并转换为 MCP 工具
- `RestEndpointScanner` — 扫描 REST 端点，支持多种发现策略
- `RestEndpointDescriptor` — REST 端点中间表示（httpMethod, path, parameters, requestBody）
- `RestParameter` — 参数描述（name, type, location: PATH/QUERY/HEADER/COOKIE）
- `RestToolInvoker` — 将 MCP 工具调用转换为 HTTP 请求并执行
- `SimpleHttpClient` — 基于 `HttpURLConnection` 的轻量 HTTP 客户端

### 发现策略（可扩展）

1. `AnnotationDiscoveryStrategy` — 扫描 `@McpExpose` / `@McpTool` 注解（主要路径）
2. `OpenApiDiscoveryStrategy` — 解析 OpenAPI/Swagger 文档（适用于外部服务）

### 工具命名规则

| HTTP Method | Path | 生成的工具名 |
|---|---|---|
| GET | /api/users | users_list |
| GET | /api/users/{id} | users_getById |
| POST | /api/users | users_create |
| PUT | /api/users/{id} | users_updateById |
| DELETE | /api/users/{id} | users_deleteById |

### 请求体处理
- 简单对象（扁平、仅原始类型字段）：展平为顶层工具参数
- 复杂/嵌套对象：包装为单个 `requestBody` 参数

---

## 8. 安全模块 (`micro-mcp-security`)

包：`io.micromcp.security`

### 架构：过滤器链

请求处理流程：`Transport → SecurityFilterChain → ProtocolHandler`

```
AuthenticationFilter (order=100)
    → AuthorizationFilter (order=200)
        → RateLimitFilter (order=300)
            → MethodHandler (实际处理)
```

### 认证 (`authn`)
- `Authenticator` 接口 — 支持多种认证方式
- `ApiKeyAuthenticator` — API Key 认证（查询 `ApiKeyStore`）
- `JwtAuthenticator` — JWT Bearer Token 认证
- `AuthenticationFilter` — 安全过滤器，`initialize` 和 `ping` 方法免认证

### 授权 (`authz`)
- `Authorizer` 接口
- `RoleBasedAuthorizer` — 基于角色的授权（角色 → 工具名模式匹配）
- `AclAuthorizer` — 基于 ACL 的授权（用户 → 工具名列表）
- `AuthorizationFilter` — 拦截 `tools/call` 和 `resources/read`

### 速率限制 (`ratelimit`)
- `RateLimiter` 接口
- `FixedWindowRateLimiter` — 固定窗口计数器（ConcurrentHashMap + AtomicInteger）
- `SlidingWindowRateLimiter` — 滑动窗口（时间戳队列，更精确）
- `RateLimitFilter` — 安全过滤器
- `RateLimitKeyStrategy` — 限流键策略：按会话 / 按用户 / 按工具 / 组合

### 安全错误码
| 错误码 | 含义 |
|---|---|
| -32001 | 认证失败 |
| -32002 | 授权拒绝 |
| -32003 | 速率限制超出（附带 retryAfterMs） |

---

## 9. 运行模式

### McpServer — 核心组装类 (`micro-mcp-server`)

```java
public class McpServer implements Lifecycle {
    // 启动流程：
    // 1. 运行协议适配器，发现并注册工具/资源
    // 2. 将消息处理器连接到传输层
    // 3. 启动传输层，开始接受连接
}
```

### McpServerBuilder — 流式构建

```java
McpServer server = McpServer.builder()
    .sseTransport(8080)
    .restAdapter("http://localhost:8080", "com.example.api")
    .security(sec -> sec
        .authenticator(new ApiKeyAuthenticator(keyStore))
        .rateLimiter(new FixedWindowRateLimiter(100, 60_000)))
    .build();
```

传输和适配器通过 `ServiceLoader` SPI 自动发现。

### 独立进程模式 (`micro-mcp-standalone`)
- `McpStandaloneMain.main()` — 加载配置文件，构建服务器，注册 shutdown hook
- 支持 CLI 参数：`--config path`, `--transport stdio`
- 自动搜索默认配置文件：`micro-mcp.yml`, `micro-mcp.yaml`, `micro-mcp.properties`

### 嵌入式 SDK 模式 (`micro-mcp-sdk`)

```java
// 零配置启动（读取 classpath 上的 micro-mcp.yml）
MicroMcp.start();

// 编程式配置
MicroMcp mcp = MicroMcp.builder()
    .scanPackages("com.example.tools")
    .port(9090)
    .transport("sse")
    .build();
mcp.startAsync();  // 后台启动，不阻塞
// ... 应用继续运行 ...
mcp.stop();        // 应用关闭时停止
```

---

## 10. 配置系统 (`micro-mcp-config`)

### 配置文件示例 (`micro-mcp.yml`)

```yaml
server:
  name: "my-mcp-server"
  version: "1.0.0"

transport:
  type: sse
  port: 8080
  basePath: "/mcp"

scanner:
  basePackages:
    - "com.example.tools"
  recursive: true

security:
  enabled: false
  rateLimit:
    enabled: true
    maxRequestsPerMinute: 120
```

### 配置加载优先级（高覆盖低）
1. 系统属性（`-Dmicro-mcp.transport.port=9090`）
2. YAML 配置文件
3. 内置默认值

### 核心类
- `McpServerConfig` — 根配置 POJO（含 ServerConfig, TransportConfig, ScannerConfig, SecurityConfig 等嵌套类）
- `McpConfigLoader` — 加载引擎，使用 SnakeYAML 解析 + 反射式系统属性覆盖

---

## 11. 注解扫描器 (`micro-mcp-scanner`)

### 核心类
- `ClassScanner` — 纯 Java 实现的包扫描器
  - 支持 `file:` 协议（开发时的 exploded 目录）
  - 支持 `jar:` 协议（生产环境的 JAR 包）
  - 使用 `Class.forName(name, false, classLoader)` 避免触发静态初始化
- `ScanResult` — 不可变的扫描结果（toolClasses, resourceClasses, promptClasses）

无第三方依赖，纯 `java.*` API。

---

## 实现计划

### Phase 1: 基础骨架
1. 创建 Gradle 多模块项目结构和 `build.gradle` / `settings.gradle`
2. 实现 `micro-mcp-core`：领域模型、注解、核心接口
3. 实现 `micro-mcp-config`：配置 POJO + McpConfigLoader
4. 实现 `micro-mcp-scanner`：ClassScanner + ScanResult

### Phase 2: 协议层
5. 实现 `micro-mcp-protocol`：JSON-RPC 2.0 编解码 + MCP 方法处理器
6. 实现 `micro-mcp-transport-api`：传输层抽象接口
7. 实现 `micro-mcp-transport-sse`：SSE 传输（基于 JDK HttpServer）

### Phase 3: REST 适配器
8. 实现 `micro-mcp-adapter-api`：适配器抽象接口
9. 实现 `micro-mcp-adapter-rest`：REST 端点扫描 + HTTP 调用 + 工具转换

### Phase 4: 组装与运行
10. 实现 `micro-mcp-server`：McpServer + McpServerBuilder
11. 实现 `micro-mcp-standalone`：独立进程启动器
12. 实现 `micro-mcp-sdk`：嵌入式 SDK 入口

### Phase 5: 安全与扩展
13. 实现 `micro-mcp-security`：认证/授权/速率限制过滤器链
14. 实现 `micro-mcp-transport-stdio` 和 `micro-mcp-transport-websocket`

### Phase 6: 测试与验证
15. 单元测试：各模块核心逻辑
16. 集成测试：端到端 MCP 工具发现和调用
17. 编写示例项目：一个简单的 REST 服务 + micro-mcp 注册

## 验证方式

1. 启动示例 REST 服务 + micro-mcp standalone
2. 使用 MCP Inspector 或 curl 连接 SSE 端点
3. 发送 `initialize` → `tools/list` → `tools/call` JSON-RPC 消息
4. 验证 REST API 被正确发现并可通过 MCP 调用
