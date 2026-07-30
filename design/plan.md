# micro-mcp 技术方案

## 1. 架构设计

### 1.1 整体架构

micro-mcp 采用分层架构，自底向上分为：核心层、协议层、传输层、适配器层、安全层、组装层。

```
┌─────────────────────────────────────────────────────┐
│                   用户入口层                          │
│         standalone (CLI)  /  sdk (嵌入式)             │
├─────────────────────────────────────────────────────┤
│                   组装层 (server)                     │
│   McpServer / McpServerBuilder / ServiceLoader SPI   │
├──────────┬──────────┬───────────────┬───────────────┤
│ 协议层    │ 传输层    │ 适配器层       │ 扫描器 / 配置  │
│ protocol │ transport │ adapter       │ scanner/config│
├──────────┴───────────┴───────────────┴───────────────┤
│                  安全基线（当前在 transport 层）       │
│     未来独立模块：micro-mcp-security（过滤器链）       │
├─────────────────────────────────────────────────────┤
│                  核心层 (core)                        │
│     领域模型 / 注解 / 函数式接口 / SPI 定义             │
└─────────────────────────────────────────────────────┘
```

### 1.2 请求处理流程

**当前流程**:

```
Client
  │
  ▼
Transport (SSE / Streamable HTTP / Stdio)
  │  接收 JSON-RPC 消息
  ▼
McpProtocolHandler
  │  根据 method 路由到对应 MethodHandler
  ▼
MethodHandler (initialize / tools/list / tools/call / ...)
  │
  ▼
McpRegistry (查询工具/资源/提示模板)
  │
  ▼
ToolInvoker / ResourceReader / PromptRenderer
  │  执行实际业务逻辑
  ▼
Transport → 响应返回 Client
```

传输层在执行 HTTP 请求校验时应用当前安全基线：绑定地址、Bearer Token、CORS / Origin 校验。

**当前流程（含 `micro-mcp-security`，Partial）**

```
Client
  │
  ▼
Transport
  │
  ▼
SecurityFilterChain (optional; when security.enabled)
  │  AuthenticationFilter (order=100)
  │  AuthorizationFilter  (order=200)
  │  RateLimitFilter      (order=300)
  ▼
McpProtocolHandler
  │
  ▼
MethodHandler
```

当未配置方法级安全链时，请求仍按原始流程直接由 `Transport → McpProtocolHandler` 处理。

### 1.3 SPI 插件机制

框架通过 `java.util.ServiceLoader` 实现插件化扩展。已实现的 SPI 接口及配置文件路径：

- `io.micromcp.transport.McpTransportFactory` — 传输层插件
  - SPI 文件：`META-INF/services/io.micromcp.transport.McpTransportFactory`
  - 内置实现：`sse`、`streamable-http`、`stdio`
- `io.micromcp.adapter.ProtocolAdapterFactory` — 协议适配器插件
  - SPI 文件：`META-INF/services/io.micromcp.adapter.ProtocolAdapterFactory`
  - 内置实现：`rest`

已扩展的 SPI（`micro-mcp-security`）：

- `Authenticator` / `Authorizer` / `RateLimiter` — 安全过滤器链插件，当前为接口契约，未通过 `ServiceLoader` 自动发现；由 `SecurityModule` 根据配置直接组装。

未来可扩展的 SPI：

- `DiscoveryStrategy` — 端点发现策略插件（注解扫描 / OpenAPI 解析）

新增插件只需实现对应 SPI 接口，并在 classpath 的 `META-INF/services/` 下注册实现类全限定名。

### 1.4 模块依赖架构

```
                    ┌────────────┐   ┌─────┐
                    │ standalone │   │ sdk │
                    └─────┬──────┘   └──┬──┘
                          │             │
                          ▼             ▼
                      ┌─────────────────┐
                      │     server      │
                      └───┬──┬──┬──┬──┬─┘
          ┌───────────────┘  │  │  │  └───────────────┐
          ▼                  ▼  │  ▼                   ▼
    ┌──────────┐    ┌────────┐  │  ┌──────────┐  ┌────────┐
    │ protocol │    │security│  │  │transport │  │ config │
    └────┬─────┘    └───┬────┘  │  └────┬─────┘  └───┬────┘
         │              │       │       │              │
         ▼              ▼       │       ▼              ▼
    ┌────────┐     ┌────────┐   │  ┌──────────┐  ┌────────┐
    │  core  │◄────│  core  │   │  │   core   │  │  core  │
    └────────┘     └────────┘   │  └──────────┘  └────────┘
                                ▼
                      ┌──────────────┐  ┌─────────┐
                      │   adapter    │  │ scanner │
                      └──────┬───────┘  └────┬────┘
                             │               │
                             ▼               ▼
                        ┌────────┐      ┌────────┐
                        │  core  │      │  core  │
                        └────────┘      └────────┘
```

> 注：`security` 既包含 `micro-mcp-transport` 中的传输层安全基线，也包含已独立的 `micro-mcp-security` 方法级过滤器链模块。`micro-mcp-security` 依赖 `core`、`protocol`、`transport`。

---

## 2. 数据结构

### 2.1 核心领域模型 (`io.micromcp.core`)

#### ToolDefinition — MCP 工具定义

```java
public class ToolDefinition {
    private String name;              // 工具唯一名称，如 "users_list"
    private String description;       // 工具描述，供 AI 模型理解用途
    private JsonSchema inputSchema;   // 输入参数的 JSON Schema
    private ToolInvoker invoker;      // 工具调用器
    private List<String> tags;        // 标签，用于分类
}
```

#### ResourceDefinition — MCP 资源定义

```java
public class ResourceDefinition {
    private String uri;               // 资源 URI，如 "file:///config.json"
    private String name;              // 资源名称
    private String description;       // 资源描述
    private String mimeType;          // MIME 类型
    private ResourceReader reader;    // 资源读取器
}
```

#### PromptDefinition — MCP 提示模板定义

```java
public class PromptDefinition {
    private String name;              // 提示模板名称
    private String description;       // 描述
    private List<PromptArgument> arguments;  // 模板参数列表
    private PromptRenderer renderer;  // 渲染器
}

public class PromptArgument {
    private String name;              // 参数名
    private String description;       // 参数描述
    private boolean required;         // 是否必填
}
```

#### JsonSchema — JSON Schema 表示

```java
public class JsonSchema {
    private String type;                          // "object", "string", "number" 等
    private Map<String, JsonSchema> properties;   // 对象属性
    private List<String> required;                // 必填字段列表
    private String description;                   // 描述
    private List<String> enumValues;              // 枚举值
    private JsonSchema items;                     // 数组元素 schema
}
```

#### ToolResult / ContentItem — 工具调用结果

```java
public class ToolResult {
    private List<ContentItem> content;  // 结果内容列表
    private boolean isError;            // 是否为错误结果
}

public class ContentItem {
    private String type;    // "text", "image", "resource"
    private String text;    // 文本内容（type=text 时）
    private String mimeType;
    private String data;    // Base64 编码数据（type=image 时）
    private String uri;     // 资源 URI（type=resource 时）
}
```

#### ResourceContent — 资源读取结果

```java
public class ResourceContent {
    private String uri;
    private String mimeType;
    private String text;       // 文本内容
    private String blob;       // Base64 编码的二进制内容
}
```

#### PromptResult — 提示模板渲染结果

```java
public class PromptResult {
    private String description;
    private List<PromptMessage> messages;
}

public class PromptMessage {
    private String role;        // "user" 或 "assistant"
    private ContentItem content;
}
```

### 2.2 JSON-RPC 2.0 模型 (`io.micromcp.protocol`)

#### JsonRpcRequest

```java
public class JsonRpcRequest {
    private String jsonrpc = "2.0";   // 协议版本，固定 "2.0"
    private Object id;                // 请求 ID（String 或 Number），通知消息为 null
    private String method;            // 方法名，如 "tools/list"
    private Map<String, Object> params;  // 参数
}
```

#### JsonRpcResponse

```java
public class JsonRpcResponse {
    private String jsonrpc = "2.0";
    private Object id;                // 对应请求的 ID
    private Object result;            // 成功结果（与 error 互斥）
    private JsonRpcError error;       // 错误信息（与 result 互斥）
}
```

#### JsonRpcError

```java
public class JsonRpcError {
    private int code;         // 错误码
    private String message;   // 错误描述
    private Object data;      // 附加数据（可选）
}
```

**标准错误码**:

| 错误码 | 常量名 | 含义 |
|---|---|---|
| -32700 | PARSE_ERROR | JSON 解析错误 |
| -32600 | INVALID_REQUEST | 无效的 JSON-RPC 请求 |
| -32601 | METHOD_NOT_FOUND | 方法不存在 |
| -32602 | INVALID_PARAMS | 无效参数 |
| -32603 | INTERNAL_ERROR | 内部错误 |
| -32001 | AUTH_FAILED | 认证失败 |
| -32002 | FORBIDDEN | 授权拒绝 |
| -32003 | RATE_LIMITED | 速率限制超出 |

### 2.3 传输层数据结构 (`io.micromcp.transport`)

#### TransportConfig

```java
public class TransportConfig {
    private String type;       // "sse", "streamable-http", "stdio"
    private int port;          // 监听端口（SSE / Streamable HTTP）
    private String basePath;   // 基础路径，默认 "/mcp"
    private String host;       // 绑定地址，默认 "127.0.0.1"
}
```

#### MessageContext — 消息上下文

```java
public class MessageContext {
    private String sessionId;              // 会话 ID
    private String rawMessage;             // 原始 JSON 消息
    private Map<String, String> headers;   // 传输层附带的头信息
    private long timestamp;                // 接收时间戳
}
```

### 2.4 REST 适配器数据结构 (`io.micromcp.adapter.rest`)

#### AdapterConfig

```java
public class AdapterConfig {
    private String protocol;           // "rest"
    private String baseUrl;            // REST 服务基础 URL
    private List<String> scanPackages; // 扫描包路径
    private Map<String, String> defaultHeaders;  // 默认请求头
    private int connectTimeout;        // 连接超时（毫秒）
    private int readTimeout;           // 读取超时（毫秒）
}
```

#### RestEndpointDescriptor — REST 端点描述

```java
public class RestEndpointDescriptor {
    private String httpMethod;             // GET, POST, PUT, DELETE
    private String path;                   // 路径模板，如 "/api/users/{id}"
    private String description;            // 端点描述
    private List<RestParameter> parameters;
    private RestRequestBody requestBody;   // 请求体描述（可选）
    private String responseType;           // 响应类型
}
```

#### RestParameter — REST 参数描述

```java
public class RestParameter {
    private String name;
    private String type;           // "string", "integer", "boolean" 等
    private ParameterLocation location;  // PATH, QUERY, HEADER, COOKIE
    private boolean required;
    private String defaultValue;
    private String description;
}

public enum ParameterLocation {
    PATH, QUERY, HEADER, COOKIE
}
```

#### RestRequestBody

```java
public class RestRequestBody {
    private String contentType;    // "application/json"
    private JsonSchema schema;     // 请求体 JSON Schema
    private boolean required;
    private boolean flatten;       // 是否展平为顶层参数
}
```

### 2.5 安全模块数据结构 (`micro-mcp-security`)

`micro-mcp-security` 已作为独立模块实现，提供方法级认证、授权和速率限制。当前状态为 **Partial**（已接入 server/standalone，SDK 接入和 header 大小写敏感等细节待完善）。

#### SecurityContext — 安全上下文

```java
public class SecurityContext {
    private String principal;          // 认证主体（用户名/API Key ID）
    private Set<String> roles;         // 角色集合
    private Map<String, Object> claims; // JWT claims 或其他属性
    private long authenticatedAt;      // 认证时间戳
}
```

#### SecurityFilterChain

```java
public class SecurityFilterChain {
    private List<SecurityFilter> filters;  // 按 order 排序的过滤器列表

    public JsonRpcResponse process(MessageContext context, JsonRpcRequest request) {
        // 依次执行过滤器链，最终到达 MethodHandler
    }
}

public interface SecurityFilter {
    int getOrder();
    JsonRpcResponse filter(MessageContext context, JsonRpcRequest request, FilterChain chain);
}
```

#### RateLimitConfig

```java
public class RateLimitConfig {
    private boolean enabled;
    private int maxRequests;           // 最大请求数
    private long windowMs;             // 时间窗口（毫秒）
    private RateLimitKeyStrategy keyStrategy;  // 限流键策略
}

public enum RateLimitKeyStrategy {
    BY_SESSION,    // 按会话限流
    BY_USER,       // 按用户限流
    BY_TOOL,       // 按工具限流
    COMBINED       // 组合限流（用户 + 工具）
}
```

### 2.6 配置数据结构 (`io.micromcp.config`)

#### McpServerConfig — 根配置

```java
public class McpServerConfig {
    private Server server;
    private Transport transport;
    private RestAdapter rest;
    private Security security;
}

public class Server {
    private String name = "micro-mcp";    // 服务器名称
    private String version = "1.0.0";     // 版本号
}

public class Transport {
    private String type = "sse";          // "sse", "streamable-http", "stdio"
    private String host = "127.0.0.1";    // 绑定地址
    private int port = 8080;              // 监听端口
    private String basePath = "/mcp";     // 基础路径
}

public class RestAdapter {
    private String baseUrl = "";          // REST 服务基础 URL
    private List<String> scanPackages;    // 扫描包路径
    private String openApiFile = "";      // OpenAPI 文件路径
    private Map<String, String> defaultHeaders;
    private int connectTimeout = 5000;    // 连接超时（毫秒）
    private int readTimeout = 30000;      // 读取超时（毫秒）
}

public class Security {
    private boolean enabled = false;
    private String bearerToken = "";
    private List<String> allowedOrigins = new ArrayList<String>();
}
```

> 注：`io.micromcp.transport.SecurityConfig` 与上述 `McpServerConfig.Security` 字段对应，由 `StandaloneMcpServer` 在构建 `TransportConfig` 时转换使用。未来完整安全模块（`micro-mcp-security`）将引入独立的 `AuthConfig`、`RateLimitConfig` 等结构。

### 2.7 扫描器数据结构 (`io.micromcp.scanner`)

#### ScanResult — 扫描结果

```java
public class ScanResult {
    private final List<Class<?>> toolClasses;       // 标注 @McpToolSource 或 @McpExpose 的类
    private final List<Class<?>> resourceClasses;   // 标注 @McpResourceSource 的类
    private final List<Class<?>> promptClasses;     // 包含 @McpPrompt 方法的类
}
```

---

## 3. 接口定义

### 3.1 核心接口 (`io.micromcp.core`)

#### Lifecycle — 生命周期管理

```java
public interface Lifecycle {
    void start() throws McpException;
    void stop();
    boolean isRunning();
}
```

#### McpRegistry — 中央注册表

```java
public interface McpRegistry {
    // 工具
    void registerTool(ToolDefinition tool);
    void unregisterTool(String name);
    ToolDefinition getTool(String name);
    List<ToolDefinition> listTools();

    // 资源
    void registerResource(ResourceDefinition resource);
    ResourceDefinition getResource(String uri);
    List<ResourceDefinition> listResources();

    // 提示模板
    void registerPrompt(PromptDefinition prompt);
    PromptDefinition getPrompt(String name);
    List<PromptDefinition> listPrompts();
}
```

#### ToolInvoker — 工具调用器

```java
@FunctionalInterface
public interface ToolInvoker {
    ToolResult invoke(Map<String, Object> arguments) throws ToolInvocationException;
}
```

#### ResourceReader — 资源读取器

```java
@FunctionalInterface
public interface ResourceReader {
    ResourceContent read(String uri) throws ResourceReadException;
}
```

#### PromptRenderer — 提示模板渲染器

```java
@FunctionalInterface
public interface PromptRenderer {
    PromptResult render(Map<String, String> arguments);
}
```

### 3.2 协议层接口 (`io.micromcp.protocol`)

#### MethodHandler — JSON-RPC 方法处理器

```java
@FunctionalInterface
public interface MethodHandler {
    Object handle(Map<String, Object> params) throws JsonRpcException;
}
```

#### McpProtocolHandler — 协议路由器

```java
public class McpProtocolHandler {
    void registerHandler(String method, MethodHandler handler);
    JsonRpcResponse handleRequest(JsonRpcRequest request);
}
```

#### JsonRpcCodec — 编解码器

```java
public class JsonRpcCodec {
    JsonRpcRequest decodeRequest(String json) throws JsonRpcException;
    String encodeResponse(JsonRpcResponse response);
    String encodeRequest(JsonRpcRequest request);
}
```

### 3.3 传输层接口 (`io.micromcp.transport`)

#### McpTransport — 传输层抽象

```java
public interface McpTransport extends Lifecycle {
    void setMessageHandler(MessageHandler handler);
    void sendMessage(String sessionId, String message);
    void broadcast(String message);
    String getType();
}
```

#### MessageHandler — 消息处理回调

```java
@FunctionalInterface
public interface MessageHandler {
    String onMessage(MessageContext context);
}
```

#### McpTransportFactory — 传输层工厂（SPI）

```java
public interface McpTransportFactory {
    String getType();
    McpTransport create(TransportConfig config);
}
```

### 3.4 适配器层接口 (`io.micromcp.adapter`)

#### ProtocolAdapter — 协议适配器

```java
public interface ProtocolAdapter extends Lifecycle {
    String getProtocol();
    List<ToolDefinition> discoverTools(AdapterConfig config);
}
```

#### ProtocolAdapterFactory — 适配器工厂（SPI）

```java
public interface ProtocolAdapterFactory {
    String getProtocol();
    ProtocolAdapter create(AdapterConfig config);
}
```

#### DiscoveryStrategy — 端点发现策略

```java
public interface DiscoveryStrategy {
    String getName();
    List<RestEndpointDescriptor> discover(DiscoveryContext context);
}
```

### 3.5 安全层接口（未来 `micro-mcp-security`）

以下接口描述计划中的独立安全模块，当前版本仅在 `micro-mcp-transport` 中提供安全基线。

#### Authenticator — 认证器

```java
public interface Authenticator {
    SecurityContext authenticate(MessageContext context) throws AuthenticationException;
    String getType();
}
```

#### Authorizer — 授权器

```java
public interface Authorizer {
    boolean authorize(SecurityContext securityContext, String resource, String action);
}
```

#### RateLimiter — 速率限制器

```java
public interface RateLimiter {
    boolean tryAcquire(String key);
    long getRetryAfterMs(String key);
    void reset(String key);
}
```

#### SecurityFilter — 安全过滤器

```java
public interface SecurityFilter {
    int getOrder();
    JsonRpcResponse filter(MessageContext context, JsonRpcRequest request, FilterChain chain);
}

public interface FilterChain {
    JsonRpcResponse proceed(MessageContext context, JsonRpcRequest request);
}
```

### 3.6 配置层接口 (`io.micromcp.config`)

#### McpConfigLoader — 配置加载器

```java
public final class McpConfigLoader {
    static McpServerConfig load(String path) throws IOException;
    static McpServerConfig fromPropertiesFile(String path) throws IOException;
    static McpServerConfig fromProperties(InputStream input) throws IOException;
    static McpServerConfig fromProperties(Properties properties);
    static McpServerConfig fromJsonFile(String path) throws IOException;
    static McpServerConfig fromJson(InputStream input) throws IOException;
}
```

- `load(String)` 根据文件扩展名自动选择 properties 或 JSON 解析。
- 系统属性覆盖当前未实现，计划后续补充。

### 3.7 扫描器接口 (`io.micromcp.scanner`)

#### ClassScanner — 类扫描器

```java
public class ClassScanner {
    ScanResult scan(List<String> basePackages, boolean recursive);
    ScanResult scan(List<String> basePackages, boolean recursive, ClassLoader classLoader);
}
```

### 3.8 服务器组装接口 (`io.micromcp.server`)

#### McpServer — 服务器

```java
public class McpServer implements Lifecycle {
    static McpServerBuilder builder();
    void start() throws McpException;
    void stop();
    boolean isRunning();
    McpRegistry getRegistry();
}
```

#### McpServerBuilder — 流式构建器

```java
public class McpServerBuilder {
    McpServerBuilder serverName(String name);
    McpServerBuilder serverVersion(String version);
    McpServerBuilder transport(McpTransport transport);
    McpServerBuilder transport(String type, TransportConfig config);
    McpServerBuilder registry(McpRegistry registry);
    McpServerBuilder restAdapter(AdapterConfig config);
    McpServerBuilder scanPackage(String basePackage);
    McpServerBuilder scanPackages(List<String> basePackages);
    McpServerBuilder openApiSpec(String specJson);
    McpServer build();
}
```

- `transport(McpTransport)` 直接传入已创建的传输实例。
- `transport(String, TransportConfig)` 通过 `TransportRegistry` 按 SPI 类型查找并创建传输。
- `restAdapter(AdapterConfig)` 通过 `AdapterRegistry` 按协议类型（当前为 `rest`）查找适配器。

### 3.9 SDK 入口接口 (`io.micromcp.sdk`)

#### MicroMcp — 嵌入式 SDK

```java
public final class MicroMcp {
    static Builder builder();
}

public class Builder {
    Builder serverName(String serverName);
    Builder serverVersion(String serverVersion);
    Builder transport(McpTransport transport);
    Builder transport(String type, TransportConfig config);
    Builder sseTransport(String host, int port);
    Builder sseTransport(String host, int port, String basePath);
    Builder streamableHttpTransport(String host, int port);
    Builder streamableHttpTransport(String host, int port, String basePath);
    Builder stdioTransport();
    Builder stdioTransport(InputStream input, OutputStream output);
    Builder bearerAuth(String token);
    Builder allowedOrigins(List<String> origins);
    Builder restBaseUrl(String baseUrl);
    Builder restConnectTimeout(int millis);
    Builder restReadTimeout(int millis);
    Builder scanPackage(String basePackage);
    Builder openApiSpec(String specJson);
    McpServer build();
    McpServer start() throws McpException;
}
```

- `transport(String, TransportConfig)` 通过 `TransportRegistry` 按 SPI 类型选择传输。
- `stdioTransport(InputStream, OutputStream)` 用于测试或自定义标准输入输出。
