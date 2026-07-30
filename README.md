# micro-mcp 设计文档

## Context

micro-mcp 是一个 Java 框架，目标是将微服务接口以零代码方式注册为 MCP (Model Context Protocol) 工具，让 AI 模型能够直接发现和调用微服务 API。框架自行实现 MCP 协议（JSON-RPC 2.0），支持多种传输层和微服务协议，第一版优先支持 REST API + SSE 传输。

## 核心约束

- Java 8 兼容，纯 Java（无 Spring）
- Gradle 多模块构建
- 自行实现 MCP 协议（不依赖现有 MCP Java SDK）
- SPI 插件架构，便于扩展

---

## 1. Gradle 多模块结构

```
micro-mcp/
├── settings.gradle
├── build.gradle                          # 根构建：共享配置，Java 8 target
├── micro-mcp-core/                       # 核心领域模型、接口、注解、SPI
├── micro-mcp-protocol/                   # MCP 协议（JSON-RPC 2.0）实现
├── micro-mcp-transport/                  # 传输层抽象 + 实现（SSE / Streamable HTTP / Stdio）
├── micro-mcp-security/                   # 方法级安全过滤器链（认证 / 授权 / 限流）
├── micro-mcp-adapter/                    # 协议适配器抽象 + REST 适配器实现
├── micro-mcp-config/                     # 配置加载（properties / JSON）
├── micro-mcp-scanner/                    # 注解扫描和发现引擎
├── micro-mcp-server/                     # 服务器组装 + 独立进程启动器（main class）
└── micro-mcp-sdk/                        # 嵌入式 SDK（用户单一依赖入口）
```

模块依赖关系：
```
              sdk ──> server
standalone ──> server
server ──> protocol, transport, security, adapter, config, scanner
protocol ──> core
security ──> core, protocol, transport
transport ──> core
adapter ──> core
config ──> core
scanner ──> core
```

第三方依赖（均 Java 8 兼容）：
- `gson:2.10.1` — JSON 解析
- `slf4j-api:1.7.36` — 日志门面
- JDK 内置 `com.sun.net.httpserver` — SSE / Streamable HTTP 的 HTTP 服务器
- `Java-WebSocket:1.5.4` — WebSocket 传输（已实现，实验性）
- `snakeyaml:1.33` — YAML 配置解析（已实现）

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

## 5. 传输层 (`micro-mcp-transport`)

### 抽象接口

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

内置实现通过 `META-INF/services/io.micromcp.transport.McpTransportFactory` 注册，运行时由 `TransportRegistry` 通过 `ServiceLoader` 加载。新增传输只需实现 `McpTransportFactory` 并在 classpath 中放置 SPI 文件。

### SSE 传输
- 基于 JDK 内置 `com.sun.net.httpserver`
- `GET <basePath>/sse` — SSE 事件流（客户端订阅）
- `POST <basePath>/messages` — 客户端发送 JSON-RPC 消息
- 响应通过 SSE 事件推送回客户端

### Streamable HTTP 传输
- 基于 JDK 内置 `com.sun.net.httpserver`
- `POST <basePath>` — 接受 JSON-RPC 消息并返回 JSON 响应
- `GET <basePath>` — 打开 SSE 流用于服务器主动推送
- 基本实现当前 MCP HTTP 传输模型；session 生命周期校验（创建、验证、终止）仍在完善中，状态为 **Partial**

### Stdio 传输
- 从 stdin 逐行读取 JSON-RPC 消息，响应写入 stdout
- 适用于 Claude Desktop 等 CLI 客户端

### WebSocket 传输（实验性）
- 基于 `Java-WebSocket` 库
- 全双工通信
- 已实现但属于非标准自定义传输；session 可靠性、消息顺序、重连等尚未达到生产级别。对应路线图 **P3-1 Experimental**。

---

## 6. 协议适配器层 (`micro-mcp-adapter`)

### 抽象接口

```java
public interface ProtocolAdapter extends Lifecycle {
    String getProtocol();
    List<ToolDefinition> discoverTools(List<Class<?>> toolClasses);
}

public interface ProtocolAdapterFactory {  // SPI 发现
    String getProtocol();
    ProtocolAdapter create(AdapterConfig config);
}
```

内置 REST 适配器通过 `META-INF/services/io.micromcp.adapter.ProtocolAdapterFactory` 注册，运行时由 `AdapterRegistry` 通过 `ServiceLoader` 加载。

### REST 适配器核心组件

- `RestProtocolAdapter` — REST 协议适配器，发现端点并转换为 MCP 工具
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

## 7. 安全 (`micro-mcp-transport` + `micro-mcp-security`)

### 传输层安全基线

当前版本在传输层提供最小可用的安全控制，满足公开传输场景的基本需求。

- **绑定地址控制**：默认绑定 `127.0.0.1`，避免开发/测试时意外暴露到公网。
- **Bearer Token 认证**：配置 `security.bearerToken` 后，HTTP 传输要求请求头 `Authorization: Bearer <token>`。
- **CORS / Origin 校验**：配置 `security.allowedOrigins` 限制允许的请求来源；未启用安全时默认允许 `*`。
- **安全开关**：`security.enabled` 统一控制上述校验是否生效。

### 方法级安全过滤器链 (`micro-mcp-security`)

已实现独立模块，采用过滤器链架构：

```
Transport → SecurityFilterChain → ProtocolHandler

AuthenticationFilter (order=100)
    → AuthorizationFilter (order=200)
        → RateLimitFilter (order=300)
            → MethodHandler
```

当前能力：
- **认证**：`ApiKeyAuthenticator` 支持 `Authorization: Bearer <key>` 或 `X-API-Key`。
- **授权**：`RoleBasedAuthorizer`（角色 → 资源模式）和 `AclAuthorizer`（用户 → 资源列表）。
- **速率限制**：`FixedWindowRateLimiter`，支持按 session / 用户 / 工具 / 组合限流。
- **扩展错误码**：`-32001`（认证失败）、`-32002`（授权拒绝）、`-32003`（速率限制超出）。

状态：**Partial**。已接入 `McpServer` 和 `StandaloneMcpServer`，可通过 JSON/YAML 或 Java API 配置；`MicroMcp.Builder` 尚未接入方法级安全链，HTTP header 查找大小写敏感，限流状态无过期清理。JWT、滑动窗口限流已 deferred。

---

## 8. 配置系统 (`micro-mcp-config`)

### 配置文件示例 (`micro-mcp.properties`)

```properties
server.name=my-mcp-server
server.version=1.0.0

transport.type=sse
transport.host=127.0.0.1
transport.port=8080
transport.basePath=/mcp

rest.baseUrl=http://localhost:8080
rest.scanPackages=com.example.tools
rest.connectTimeout=5000
rest.readTimeout=30000

security.enabled=false
```

当前配置加载器支持 `properties`、`json`、`yaml`、`yml` 格式文件。properties 适合简单键值；复杂的认证/授权/限流映射（如 `apiKeys`、`rolePermissions`、`acl`）需要通过 JSON/YAML 或 Java API 配置。

### 配置加载优先级（高覆盖低）
1. 系统属性（`-Dmicro-mcp.transport.port=9090`）
2. 配置文件（properties 或 JSON）
3. 内置默认值

### 核心类
- `McpServerConfig` — 根配置 POJO（含 Server、Transport、RestAdapter、Security 等嵌套类）
- `McpConfigLoader` — 加载引擎，支持 properties / JSON + 反射式系统属性覆盖

---

## 9. 注解扫描器 (`micro-mcp-scanner`)

### 核心类
- `ClassScanner` — 纯 Java 实现的包扫描器
  - 支持 `file:` 协议（开发时的 exploded 目录）
  - 支持 `jar:` 协议（生产环境的 JAR 包）
  - 使用 `Class.forName(name, false, classLoader)` 避免触发静态初始化
- `ScanResult` — 不可变的扫描结果（toolClasses, resourceClasses, promptClasses）

无第三方依赖，纯 `java.*` API。

---

## 10. 运行模式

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
TransportConfig transportConfig = new TransportConfig();
transportConfig.setHost("127.0.0.1");
transportConfig.setPort(8080);

McpServer server = McpServer.builder()
    .transport("sse", transportConfig)
    .restAdapter(config)
    .scanPackage("com.example.api")
    .build();
```

或直接传入已创建的 transport/adapter 实例：

```java
McpServer server = McpServer.builder()
    .transport(new SseTransport(config))
    .restAdapter(config)
    .build();
```

传输和适配器通过 `ServiceLoader` SPI 自动发现。

### 独立进程模式 (`micro-mcp-server`)
- 主类：`io.micromcp.server.StandaloneMcpServer`
- 用法（通过 Gradle Application Plugin 生成的启动脚本）：`micro-mcp-server <config.(properties|json|yaml|yml)>`
- 直接 `java -jar micro-mcp-server-*.jar` 目前不可用，因为 JAR 尚未配置 `Main-Class` / fat-JAR 打包。对应路线图 **P0-4 Partial**。
- 加载配置文件并构建服务器，注册 shutdown hook

### 嵌入式 SDK 模式 (`micro-mcp-sdk`)

```java
// 编程式配置
McpServer mcp = MicroMcp.builder()
    .scanPackage("com.example.tools")
    .sseTransport("127.0.0.1", 9090)
    .restBaseUrl("http://localhost:8080")
    .build();

mcp.start();  // 前台启动，阻塞当前线程
// ... 应用运行 ...
mcp.stop();   // 应用关闭时停止
```

也支持通过 transport 类型字符串选择传输层：

```java
TransportConfig config = new TransportConfig();
config.setHost("127.0.0.1");
config.setPort(9090);
McpServer mcp = MicroMcp.builder()
    .transport("streamable-http", config)
    .build();
```

---

## 实现计划

### Phase 1: 基础骨架
1. 创建 Gradle 多模块项目结构和 `build.gradle` / `settings.gradle`
2. 实现 `micro-mcp-core`：领域模型、注解、核心接口
3. 实现 `micro-mcp-config`：配置 POJO + McpConfigLoader
4. 实现 `micro-mcp-scanner`：ClassScanner + ScanResult

### Phase 2: 协议层
5. 实现 `micro-mcp-protocol`：JSON-RPC 2.0 编解码 + MCP 方法处理器
6. 实现 `micro-mcp-transport`：传输层抽象 + SSE / Streamable HTTP / Stdio 实现

### Phase 3: REST 适配器
7. 实现 `micro-mcp-adapter`：适配器抽象 + REST 端点扫描 + HTTP 调用 + 工具转换

### Phase 4: 组装与运行
8. 实现 `micro-mcp-server`：McpServer + McpServerBuilder + StandaloneMcpServer
9. 实现 `micro-mcp-sdk`：嵌入式 SDK 入口 MicroMcp
10. 引入 SPI 工厂：`McpTransportFactory`、`ProtocolAdapterFactory`，通过 ServiceLoader 发现

### Phase 5: 安全与扩展
11. 实现 `micro-mcp-security`：认证/授权/速率限制过滤器链 — **Partial**
12. 实现 WebSocket 传输 — **Experimental（路线图 P3-1）**
13. 引入 YAML 配置支持 — **Implemented（路线图 P2-10）**

### Phase 6: 测试与验证
14. 单元测试：各模块核心逻辑
15. 集成测试：端到端 MCP 工具发现和调用
16. 编写示例项目：一个简单的 REST 服务 + micro-mcp 注册

## 验证方式

1. 启动示例 REST 服务 + micro-mcp standalone
2. 使用 MCP Inspector 或 curl 连接 SSE 端点
3. 发送 `initialize` → `tools/list` → `tools/call` JSON-RPC 消息
4. 验证 REST API 被正确发现并可通过 MCP 调用
