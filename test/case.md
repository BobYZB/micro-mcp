# micro-mcp 测试用例

> 覆盖 design/tasks.md 全部 15 个任务的功能场景、边界条件与异常路径。
> 测试框架：JUnit 4（Java 8 兼容），无 Spring 依赖。

---

## 目录

- [TC-001 核心领域模型](#tc-001-核心领域模型)
- [TC-002 注解体系](#tc-002-注解体系)
- [TC-003 配置系统](#tc-003-配置系统)
- [TC-004 包扫描器](#tc-004-包扫描器)
- [TC-005 MCP 协议层 — JSON-RPC 编解码](#tc-005-mcp-协议层--json-rpc-编解码)
- [TC-006 MCP 协议层 — MethodHandler 路由](#tc-006-mcp-协议层--methodhandler-路由)
- [TC-007 MCP 协议层 — 内置 Handler 行为](#tc-007-mcp-协议层--内置-handler-行为)
- [TC-008 传输层 — SSE 传输](#tc-008-传输层--sse-传输)
- [TC-009 传输层 — Stdio 传输](#tc-009-传输层--stdio-传输)
- [TC-010 传输层 — WebSocket 传输](#tc-010-传输层--websocket-传输)
- [TC-011 REST 适配器 — 端点发现](#tc-011-rest-适配器--端点发现)
- [TC-012 REST 适配器 — 工具命名规则](#tc-012-rest-适配器--工具命名规则)
- [TC-013 REST 适配器 — HTTP 请求转发](#tc-013-rest-适配器--http-请求转发)
- [TC-014 REST 适配器 — 请求体处理](#tc-014-rest-适配器--请求体处理)
- [TC-015 安全模块 — 认证](#tc-015-安全模块--认证)
- [TC-016 安全模块 — 授权](#tc-016-安全模块--授权)
- [TC-017 安全模块 — 速率限制](#tc-017-安全模块--速率限制)
- [TC-018 安全模块 — 过滤器链](#tc-018-安全模块--过滤器链)
- [TC-019 服务器组装层](#tc-019-服务器组装层)
- [TC-020 Standalone 启动器](#tc-020-standalone-启动器)
- [TC-021 嵌入式 SDK](#tc-021-嵌入式-sdk)
- [TC-022 集成测试 — SSE 完整 MCP 流程](#tc-022-集成测试--sse-完整-mcp-流程)
- [TC-023 集成测试 — REST 适配器端到端](#tc-023-集成测试--rest-适配器端到端)
- [TC-024 集成测试 — 安全链端到端](#tc-024-集成测试--安全链端到端)
- [TC-025 集成测试 — Stdio 端到端](#tc-025-集成测试--stdio-端到端)

---

## TC-001 核心领域模型

**对应任务**: #2
**模块**: `micro-mcp-core`

### TC-001-01 ToolDefinition 正常构建

| 字段 | 值 |
|---|---|
| 前置条件 | 无 |
| 输入 | `name="users_list"`, `description="列出所有用户"`, `tags=["user","list"]` |
| 操作 | 构建 `ToolDefinition` 对象 |
| 预期结果 | `getName()` 返回 `"users_list"`；`getTags()` 包含 2 个元素；`getInvoker()` 初始为 null |

### TC-001-02 JsonSchema 嵌套属性构建

| 字段 | 值 |
|---|---|
| 输入 | 构建 `type=object` 的 JsonSchema，包含 `name(string,required)` 和 `age(integer)` 两个属性 |
| 预期结果 | `getProperties().size() == 2`；`getRequired()` 包含 `"name"`；`age` 属性 `type == "integer"` |

### TC-001-03 JsonSchema 数组类型

| 字段 | 值 |
|---|---|
| 输入 | `type=array`，`items.type=string` |
| 预期结果 | `getItems().getType() == "string"` |

### TC-001-04 JsonSchema 枚举类型

| 字段 | 值 |
|---|---|
| 输入 | `type=string`，`enumValues=["asc","desc"]` |
| 预期结果 | `getEnumValues().containsAll(Arrays.asList("asc","desc"))` |

### TC-001-05 ToolResult 成功结果

| 字段 | 值 |
|---|---|
| 输入 | `ContentItem(type="text", text="hello")`，`isError=false` |
| 预期结果 | `isError() == false`；`getContent().get(0).getText() == "hello"` |

### TC-001-06 ToolResult 错误结果

| 字段 | 值 |
|---|---|
| 输入 | `ContentItem(type="text", text="Not found")`，`isError=true` |
| 预期结果 | `isError() == true` |

### TC-001-07 ContentItem — image 类型

| 字段 | 值 |
|---|---|
| 输入 | `type="image"`, `mimeType="image/png"`, `data="base64encodeddata"` |
| 预期结果 | `getType()=="image"`；`getData()=="base64encodeddata"` |

### TC-001-08 ContentItem — resource 类型

| 字段 | 值 |
|---|---|
| 输入 | `type="resource"`, `uri="file:///config.json"` |
| 预期结果 | `getUri()=="file:///config.json"` |

### TC-001-09 ResourceDefinition 正常构建

| 字段 | 值 |
|---|---|
| 输入 | `uri="file:///app/config.json"`, `name="config"`, `mimeType="application/json"` |
| 预期结果 | 三个字段 getter 返回对应值 |

### TC-001-10 PromptDefinition 参数列表

| 字段 | 值 |
|---|---|
| 输入 | 含 2 个 `PromptArgument`：`language(required=true)` 和 `style(required=false)` |
| 预期结果 | `getArguments().size() == 2`；`language.isRequired() == true` |

### TC-001-11 PromptResult 消息构建

| 字段 | 值 |
|---|---|
| 输入 | 两条 PromptMessage：`role=user`/`role=assistant` |
| 预期结果 | `getMessages().get(0).getRole()=="user"`；`get(1).getRole()=="assistant"` |

### TC-001-12 ResourceContent 文本内容

| 字段 | 值 |
|---|---|
| 输入 | `uri`, `mimeType="text/plain"`, `text="hello world"` |
| 预期结果 | `getText()=="hello world"`；`getBlob()==null` |

### TC-001-13 ResourceContent 二进制内容

| 字段 | 值 |
|---|---|
| 输入 | `blob="base64data"`，`text=null` |
| 预期结果 | `getBlob()=="base64data"`；`getText()==null` |

### TC-001-14 McpRegistry 注册与查询工具

| 字段 | 值 |
|---|---|
| 操作 | `registry.registerTool(tool)` → `registry.getTool("users_list")` |
| 预期结果 | 返回同一 `ToolDefinition` 实例 |

### TC-001-15 McpRegistry 查询不存在的工具

| 字段 | 值 |
|---|---|
| 操作 | `registry.getTool("nonexistent")` |
| 预期结果 | 返回 `null`（或抛出 McpException，取决于实现约定） |

### TC-001-16 McpRegistry 注销工具

| 字段 | 值 |
|---|---|
| 操作 | 注册工具 → `unregisterTool(name)` → `listTools()` |
| 预期结果 | `listTools()` 不包含已注销工具 |

### TC-001-17 McpRegistry 重复注册覆盖

| 字段 | 值 |
|---|---|
| 操作 | 注册同名工具两次（description 不同） |
| 预期结果 | `getTool(name).getDescription()` 返回第二次注册的描述 |

### TC-001-18 McpRegistry 线程安全并发注册

| 字段 | 值 |
|---|---|
| 操作 | 10 个线程并发各注册 100 个不同名工具 |
| 预期结果 | `listTools().size() == 1000`，无 ConcurrentModificationException |

---

## TC-002 注解体系

**对应任务**: #3
**模块**: `micro-mcp-core`

### TC-002-01 @McpToolSource 反射读取 namespace

| 字段 | 值 |
|---|---|
| 输入 | `@McpToolSource(namespace="user")` 标注的类 |
| 操作 | `clazz.getAnnotation(McpToolSource.class).namespace()` |
| 预期结果 | `"user"` |

### TC-002-02 @McpTool 属性读取

| 字段 | 值 |
|---|---|
| 输入 | `@McpTool(name="list_users", description="列出用户", tags={"user"})` |
| 预期结果 | 三个属性值均正确读取 |

### TC-002-03 @McpParam 属性读取

| 字段 | 值 |
|---|---|
| 输入 | `@McpParam(name="page", description="页码", required=true, defaultValue="1")` |
| 预期结果 | 四个属性值均正确读取 |

### TC-002-04 @McpParam required 默认值为 false

| 字段 | 值 |
|---|---|
| 输入 | `@McpParam(name="filter")` 不指定 required |
| 预期结果 | `required() == false` |

### TC-002-05 @McpExpose 存在性检查

| 字段 | 值 |
|---|---|
| 输入 | `@McpExpose` 标注的类 |
| 预期结果 | `clazz.isAnnotationPresent(McpExpose.class) == true` |

### TC-002-06 @McpIgnore 存在性检查

| 字段 | 值 |
|---|---|
| 输入 | 方法上标注 `@McpIgnore` |
| 预期结果 | `method.isAnnotationPresent(McpIgnore.class) == true` |

### TC-002-07 @McpResource 属性读取

| 字段 | 值 |
|---|---|
| 输入 | `@McpResource(uri="file:///config", name="config", mimeType="application/json")` |
| 预期结果 | 三个属性正确读取 |

### TC-002-08 @McpPrompt 属性读取

| 字段 | 值 |
|---|---|
| 输入 | `@McpPrompt(name="code_review", description="代码评审提示")` |
| 预期结果 | name 和 description 正确读取 |

### TC-002-09 注解保留策略为 RUNTIME

| 字段 | 值 |
|---|---|
| 操作 | 检查所有 8 个注解的 `@Retention` |
| 预期结果 | 均为 `RetentionPolicy.RUNTIME` |

### TC-002-10 注解目标正确

| 注解 | 预期 @Target |
|---|---|
| @McpToolSource | ElementType.TYPE |
| @McpTool | ElementType.METHOD |
| @McpParam | ElementType.PARAMETER |
| @McpExpose | ElementType.TYPE |
| @McpIgnore | ElementType.METHOD |
| @McpResourceSource | ElementType.TYPE |
| @McpResource | ElementType.METHOD |
| @McpPrompt | ElementType.METHOD |

---

## TC-003 配置系统

**对应任务**: #4
**模块**: `micro-mcp-config`

### TC-003-01 加载完整 YAML 配置

| 字段 | 值 |
|---|---|
| 输入 | `micro-mcp.yml`（含 server/transport/scanner/security/adapters 所有字段） |
| 预期结果 | 所有字段值与 YAML 一致，无字段丢失 |

### TC-003-02 加载最小 YAML（仅 server.name）

| 字段 | 值 |
|---|---|
| 输入 | 仅包含 `server.name: "test-server"` 的 YAML |
| 预期结果 | `server.name=="test-server"`；其余字段使用默认值 |

### TC-003-03 默认值验证

| 字段 | 预期默认值 |
|---|---|
| transport.type | `"sse"` |
| transport.port | `8080` |
| transport.basePath | `"/mcp"` |
| transport.host | `"0.0.0.0"` |
| scanner.recursive | `true` |
| security.enabled | `false` |

### TC-003-04 系统属性覆盖端口

| 字段 | 值 |
|---|---|
| 输入 | YAML 设置 `transport.port=8080`；系统属性 `-Dmicro-mcp.transport.port=9090` |
| 操作 | `loadWithOverrides(base, System.getProperties())` |
| 预期结果 | `config.getTransport().getPort() == 9090` |

### TC-003-05 系统属性覆盖传输类型

| 字段 | 值 |
|---|---|
| 输入 | `-Dmicro-mcp.transport.type=stdio` |
| 预期结果 | `config.getTransport().getType() == "stdio"` |

### TC-003-06 classpath 自动搜索 yml 文件

| 字段 | 值 |
|---|---|
| 前置条件 | classpath 上存在 `micro-mcp.yml` |
| 操作 | `McpConfigLoader.loadFromClasspath()` |
| 预期结果 | 正确加载，无异常 |

### TC-003-07 classpath 自动搜索 yaml 文件

| 字段 | 值 |
|---|---|
| 前置条件 | classpath 无 `micro-mcp.yml`，有 `micro-mcp.yaml` |
| 预期结果 | 正确加载 yaml 文件 |

### TC-003-08 classpath 自动搜索 properties 文件

| 字段 | 值 |
|---|---|
| 前置条件 | classpath 无 yml/yaml，有 `micro-mcp.properties` |
| 预期结果 | 正确加载 properties 文件 |

### TC-003-09 找不到任何配置文件

| 字段 | 值 |
|---|---|
| 前置条件 | classpath 上无任何配置文件 |
| 预期结果 | 返回含全部默认值的 `McpServerConfig`，不抛异常 |

### TC-003-10 指定路径文件不存在

| 字段 | 值 |
|---|---|
| 输入 | `load("/nonexistent/path.yml")` |
| 预期结果 | 抛出 `McpException` 或 `IOException`（明确异常类型） |

### TC-003-11 SecurityConfig 解析

| 字段 | 值 |
|---|---|
| 输入 | YAML 含 `security.enabled=true`，`auth.type=apikey`，`rateLimit.maxRequests=100` |
| 预期结果 | `security.isEnabled()==true`；`auth.getType()=="apikey"`；`rateLimit.getMaxRequests()==100` |

### TC-003-12 多 Adapter 配置解析

| 字段 | 值 |
|---|---|
| 输入 | YAML 含 2 个 adapters（不同 baseUrl） |
| 预期结果 | `getAdapters().size()==2`；两个 baseUrl 均正确 |

### TC-003-13 优先级验证（三层同时存在）

| 字段 | 值 |
|---|---|
| 输入 | 默认值=8080；YAML=9090；系统属性=7070 |
| 预期结果 | 最终端口为 7070（系统属性最高优先级） |

---

## TC-004 包扫描器

**对应任务**: #6
**模块**: `micro-mcp-scanner`

### TC-004-01 扫描带 @McpToolSource 的类

| 字段 | 值 |
|---|---|
| 前置条件 | 测试包中有 1 个 `@McpToolSource` 类 |
| 操作 | `scanner.scan(["io.test"], true)` |
| 预期结果 | `result.getToolClasses().size() == 1` |

### TC-004-02 扫描带 @McpExpose 的类归入 toolClasses

| 字段 | 值 |
|---|---|
| 输入 | `@McpExpose` 标注的类（无 @McpToolSource） |
| 预期结果 | 出现在 `toolClasses` 中 |

### TC-004-03 扫描 @McpResourceSource 类

| 字段 | 值 |
|---|---|
| 输入 | `@McpResourceSource` 标注的类 |
| 预期结果 | 出现在 `resourceClasses`，不出现在 `toolClasses` |

### TC-004-04 扫描含 @McpPrompt 方法的类

| 字段 | 值 |
|---|---|
| 输入 | 类本身无类级注解，但有方法标注 `@McpPrompt` |
| 预期结果 | 出现在 `promptClasses` |

### TC-004-05 无注解类不出现在结果中

| 字段 | 值 |
|---|---|
| 输入 | 普通 Java 类，无任何 Mcp 注解 |
| 预期结果 | 不出现在 ScanResult 任何列表中 |

### TC-004-06 recursive=false 只扫描第一层

| 字段 | 值 |
|---|---|
| 前置条件 | `io.test` 包中有 1 个注解类；`io.test.sub` 包中有 1 个注解类 |
| 操作 | `scan(["io.test"], false)` |
| 预期结果 | `result.getToolClasses().size() == 1`（子包被忽略） |

### TC-004-07 recursive=true 递归扫描子包

| 字段 | 值 |
|---|---|
| 前置条件 | 同 TC-004-06 |
| 操作 | `scan(["io.test"], true)` |
| 预期结果 | `result.getToolClasses().size() == 2` |

### TC-004-08 JAR 包扫描（jar: 协议）

| 字段 | 值 |
|---|---|
| 前置条件 | 将测试类打包为 JAR，加入 ClassLoader |
| 预期结果 | 能正确扫描 JAR 内的注解类 |

### TC-004-09 扫描不存在的包

| 字段 | 值 |
|---|---|
| 输入 | `scan(["io.nonexistent"], true)` |
| 预期结果 | 返回空 ScanResult（三个列表均为空），不抛异常 |

### TC-004-10 多包同时扫描

| 字段 | 值 |
|---|---|
| 输入 | `scan(["io.test.a", "io.test.b"], true)`，各包 1 个注解类 |
| 预期结果 | `toolClasses.size() == 2` |

### TC-004-11 同一类含多种注解

| 字段 | 值 |
|---|---|
| 输入 | 类同时标注 `@McpToolSource` 和 含 `@McpPrompt` 方法 |
| 预期结果 | 出现在 `toolClasses` 和 `promptClasses`（允许同一类在多个列表） |

### TC-004-12 ScanResult 不可变性

| 字段 | 值 |
|---|---|
| 操作 | 尝试 `result.getToolClasses().add(...)` |
| 预期结果 | 抛出 `UnsupportedOperationException` |

### TC-004-13 Class.forName 不触发静态初始化

| 字段 | 值 |
|---|---|
| 前置条件 | 目标类有 `static { throw new RuntimeException("init!"); }` 块 |
| 预期结果 | 扫描不抛异常（因 initialize=false） |

---

## TC-005 MCP 协议层 — JSON-RPC 编解码

**对应任务**: #5
**模块**: `micro-mcp-protocol`

### TC-005-01 解码合法请求

| 字段 | 值 |
|---|---|
| 输入 | `{"jsonrpc":"2.0","id":1,"method":"tools/list","params":{}}` |
| 预期结果 | `request.getMethod()=="tools/list"`；`request.getId()==1` |

### TC-005-02 解码通知消息（id 为 null）

| 字段 | 值 |
|---|---|
| 输入 | `{"jsonrpc":"2.0","method":"notifications/initialized"}` |
| 预期结果 | `request.getId()==null`；`request.getMethod()=="notifications/initialized"` |

### TC-005-03 解码字符串 id

| 字段 | 值 |
|---|---|
| 输入 | `{"jsonrpc":"2.0","id":"abc","method":"ping"}` |
| 预期结果 | `request.getId()=="abc"` |

### TC-005-04 解码 params 为 Map

| 字段 | 值 |
|---|---|
| 输入 | `{"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"users_list","arguments":{}}}` |
| 预期结果 | `params.get("name")=="users_list"` |

### TC-005-05 解码 JSON 格式错误

| 字段 | 值 |
|---|---|
| 输入 | `{invalid json}` |
| 预期结果 | 抛出 `JsonRpcException`，code == -32700 |

### TC-005-06 解码缺少 method 字段

| 字段 | 值 |
|---|---|
| 输入 | `{"jsonrpc":"2.0","id":1}` |
| 预期结果 | 抛出 `JsonRpcException`，code == -32600 |

### TC-005-07 解码缺少 jsonrpc 字段

| 字段 | 值 |
|---|---|
| 输入 | `{"id":1,"method":"ping"}` |
| 预期结果 | 抛出 `JsonRpcException`，code == -32600 |

### TC-005-08 编码成功响应

| 字段 | 值 |
|---|---|
| 输入 | `JsonRpcResponse(id=1, result={"tools":[]})` |
| 预期结果 | 输出 JSON 含 `"jsonrpc":"2.0"`、`"id":1`、`"result":{...}`，无 `"error"` 字段 |

### TC-005-09 编码错误响应

| 字段 | 值 |
|---|---|
| 输入 | `JsonRpcResponse(id=1, error=JsonRpcError(-32601,"Method not found"))` |
| 预期结果 | 输出 JSON 含 `"error":{"code":-32601,"message":"Method not found"}`，无 `"result"` 字段 |

### TC-005-10 编码通知（id 为 null）

| 字段 | 值 |
|---|---|
| 输入 | `JsonRpcResponse(id=null, result={})` |
| 预期结果 | 输出 JSON 中 id 字段为 null 或缺失 |

### TC-005-11 错误码常量值正确

| 常量 | 预期值 |
|---|---|
| PARSE_ERROR | -32700 |
| INVALID_REQUEST | -32600 |
| METHOD_NOT_FOUND | -32601 |
| INVALID_PARAMS | -32602 |
| INTERNAL_ERROR | -32603 |
| AUTH_FAILED | -32001 |
| FORBIDDEN | -32002 |
| RATE_LIMITED | -32003 |

---

## TC-006 MCP 协议层 — MethodHandler 路由

**对应任务**: #5
**模块**: `micro-mcp-protocol`

### TC-006-01 已注册 method 被正确路由

| 字段 | 值 |
|---|---|
| 操作 | 注册 `"ping"` handler → 发送 `{"method":"ping"}` 请求 |
| 预期结果 | ping handler 被调用，返回正确响应 |

### TC-006-02 未注册 method 返回 METHOD_NOT_FOUND

| 字段 | 值 |
|---|---|
| 输入 | 发送 `{"method":"unknown/method"}` |
| 预期结果 | 响应 `error.code == -32601` |

### TC-006-03 Handler 抛出 ToolInvocationException

| 字段 | 值 |
|---|---|
| 操作 | 注册会抛出 ToolInvocationException 的 handler |
| 预期结果 | 响应 `error.code == -32603`（INTERNAL_ERROR） |

### TC-006-04 Handler 抛出未知 RuntimeException

| 字段 | 值 |
|---|---|
| 操作 | handler 抛出 `NullPointerException` |
| 预期结果 | 响应 `error.code == -32603`，不向上传播 |

### TC-006-05 多 handler 注册互不干扰

| 字段 | 值 |
|---|---|
| 操作 | 注册 `tools/list` 和 `tools/call` 两个 handler，分别发送请求 |
| 预期结果 | 各自调用对应 handler，结果互不影响 |

### TC-006-06 重复注册同一 method 覆盖

| 字段 | 值 |
|---|---|
| 操作 | 注册 `ping` handler 两次（行为不同），发送请求 |
| 预期结果 | 使用第二次注册的 handler |

---

## TC-007 MCP 协议层 — 内置 Handler 行为

**对应任务**: #5

### TC-007-01 InitializeHandler 返回 protocolVersion

| 字段 | 值 |
|---|---|
| 输入 | `{"method":"initialize","params":{"protocolVersion":"2024-11-05","clientInfo":{}}}` |
| 预期结果 | `result.protocolVersion == "2024-11-05"`；`result.capabilities` 包含 `tools`/`resources`/`prompts` |

### TC-007-02 ToolsListHandler 返回空列表

| 字段 | 值 |
|---|---|
| 前置条件 | McpRegistry 为空 |
| 预期结果 | `result.tools == []` |

### TC-007-03 ToolsListHandler 返回已注册工具

| 字段 | 值 |
|---|---|
| 前置条件 | 注册 2 个工具 |
| 预期结果 | `result.tools` 长度为 2，含 name/description/inputSchema 字段 |

### TC-007-04 ToolsCallHandler 成功调用

| 字段 | 值 |
|---|---|
| 前置条件 | 注册工具 `echo`，invoker 返回 `ToolResult(text="echo:hello")` |
| 输入 | `{"method":"tools/call","params":{"name":"echo","arguments":{"msg":"hello"}}}` |
| 预期结果 | `result.content[0].text == "echo:hello"`；`result.isError == false` |

### TC-007-05 ToolsCallHandler 工具不存在

| 字段 | 值 |
|---|---|
| 输入 | `name="nonexistent_tool"` |
| 预期结果 | `error.code == -32602`（INVALID_PARAMS）或 `isError==true` 的 ToolResult |

### TC-007-06 ToolsCallHandler invoker 抛出异常

| 字段 | 值 |
|---|---|
| 前置条件 | invoker 抛出 `ToolInvocationException("DB error")` |
| 预期结果 | `result.isError==true`，`content[0].text` 包含错误信息 |

### TC-007-07 ResourcesListHandler

| 字段 | 值 |
|---|---|
| 前置条件 | 注册 1 个 ResourceDefinition |
| 预期结果 | `result.resources` 含 uri/name/mimeType 字段 |

### TC-007-08 ResourcesReadHandler 正常读取

| 字段 | 值 |
|---|---|
| 输入 | `{"method":"resources/read","params":{"uri":"file:///config.json"}}` |
| 前置条件 | reader 返回 `ResourceContent(text="content")` |
| 预期结果 | `result.contents[0].text == "content"` |

### TC-007-09 ResourcesReadHandler URI 不存在

| 字段 | 值 |
|---|---|
| 输入 | 不存在的 URI |
| 预期结果 | 响应 `error.code == -32602` |

### TC-007-10 PromptsListHandler

| 字段 | 值 |
|---|---|
| 前置条件 | 注册 1 个 PromptDefinition（含 2 个参数） |
| 预期结果 | `result.prompts[0].arguments.length == 2` |

### TC-007-11 PromptsGetHandler 正常渲染

| 字段 | 值 |
|---|---|
| 输入 | `{"method":"prompts/get","params":{"name":"code_review","arguments":{"lang":"java"}}}` |
| 预期结果 | `result.messages` 不为空，role 字段合法 |

### TC-007-12 PingHandler

| 字段 | 值 |
|---|---|
| 输入 | `{"method":"ping"}` |
| 预期结果 | `result == {}` 或 `result == null`，无 error |

---

## TC-008 传输层 — SSE 传输

**对应任务**: #7
**模块**: `micro-mcp-transport-sse`

### TC-008-01 SSE 连接建立

| 字段 | 值 |
|---|---|
| 操作 | HTTP GET `http://localhost:{port}/mcp/sse` |
| 预期结果 | 响应状态 200；`Content-Type: text/event-stream`；接收到初始 `event: endpoint` 事件含 sessionId |

### TC-008-02 POST 消息处理

| 字段 | 值 |
|---|---|
| 前置条件 | 已建立 SSE 连接，获取 sessionId |
| 操作 | POST `{"jsonrpc":"2.0","id":1,"method":"ping"}` 到 `/mcp/messages?sessionId={sessionId}` |
| 预期结果 | POST 返回 202；SSE 流接收到含 `result:{}` 的事件 |

### TC-008-03 无效 sessionId 的 POST 请求

| 字段 | 值 |
|---|---|
| 输入 | POST 携带不存在的 `sessionId` |
| 预期结果 | HTTP 404 或 400 |

### TC-008-04 多客户端并发连接

| 字段 | 值 |
|---|---|
| 操作 | 同时建立 10 个 SSE 连接，各自发送请求 |
| 预期结果 | 每个连接的响应只发送到对应 SSE 流，不串流 |

### TC-008-05 客户端断开后 session 清理

| 字段 | 值 |
|---|---|
| 操作 | 建立连接 → 断开 → 向该 sessionId POST 请求 |
| 预期结果 | 断开后内���中 session 被移除；后续 POST 返回 404 |

### TC-008-06 broadcast 发送给所有连接

| 字段 | 值 |
|---|---|
| 操作 | 建立 3 个 SSE 连接 → 调用 `transport.broadcast("ping")` |
| 预期结果 | 3 个 SSE 流均接收到消息 |

### TC-008-07 SseTransport 启动后 isRunning() 为 true

| 字段 | 值 |
|---|---|
| 操作 | `transport.start()` |
| 预期结果 | `transport.isRunning() == true`；端口被监听 |

### TC-008-08 SseTransport stop() 后端口释放

| 字段 | 值 |
|---|---|
| 操作 | `transport.start()` → `transport.stop()` |
| 预期结果 | `isRunning() == false`；端口不再被占用 |

### TC-008-09 端口冲突抛出异常

| 字段 | 值 |
|---|---|
| 前置条件 | 端口已被占用 |
| 预期结果 | `transport.start()` 抛出 `McpException` |

### TC-008-10 SPI 工厂自动发现

| 字段 | 值 |
|---|---|
| 操作 | `ServiceLoader.load(McpTransportFactory.class)` |
| 预期结果 | 能找到 `SseTransportFactory`，`getType()=="sse"` |

---

## TC-009 传输层 — Stdio 传输

**对应任务**: #14
**模块**: `micro-mcp-transport-stdio`

### TC-009-01 从 stdin 读取并通过 stdout 响应

| 字段 | 值 |
|---|---|
| 操作 | 使用 PipedInputStream/PipedOutputStream 模拟 stdin/stdout；写入 ping 请求 |
| 预期结果 | stdout 输出对应的 JSON-RPC 响应（含换行符） |

### TC-009-02 连续多条消息处理

| 字段 | 值 |
|---|---|
| 操作 | 依次写入 initialize、tools/list、ping 三条消息 |
| 预期结果 | stdout 输出三条对应响应，顺序一致 |

### TC-009-03 日志不污染 stdout

| 字段 | 值 |
|---|---|
| 操作 | 触发日志输出（DEBUG/INFO 级别） |
| 预期结果 | stdout 只含 JSON-RPC 响应行；日志输出到 stderr |

### TC-009-04 stop() 后停止读取

| 字段 | 值 |
|---|---|
| 操作 | 启动 → `transport.stop()` → 写入新消息 |
| 预期结果 | 新消息不被处理；读取线程退出 |

### TC-009-05 SPI 工厂自动发现

| 字段 | 值 |
|---|---|
| 操作 | `ServiceLoader.load(McpTransportFactory.class)` |
| 预期结果 | 能找到 `StdioTransportFactory`，`getType()=="stdio"` |

---

## TC-010 传输层 — WebSocket 传输

**对应任务**: #14
**模块**: `micro-mcp-transport-websocket`

### TC-010-01 WebSocket 连接建立

| 字段 | 值 |
|---|---|
| 操作 | WebSocket 客户端连接 `ws://localhost:{port}` |
| 预期结果 | 连接成功，onOpen 回调触发，分配 sessionId |

### TC-010-02 发送消息接收响应

| 字段 | 值 |
|---|---|
| 操作 | 发送 `{"jsonrpc":"2.0","id":1,"method":"ping"}` |
| 预期结果 | 接收到 `{"jsonrpc":"2.0","id":1,"result":{}}` |

### TC-010-03 多客户端消息隔离

| 字段 | 值 |
|---|---|
| 操作 | 2 个客户端各发送不同 id 的请求 |
| 预期结果 | 各自收到对应 id 的响应，不串包 |

### TC-010-04 客户端断开后 session 清理

| 字段 | 值 |
|---|---|
| 操作 | 连接 → 断开 |
| 预期结果 | 服务端 session map 中对应条目被移除 |

### TC-010-05 broadcast 发送给所有 WebSocket 客户端

| 字段 | 值 |
|---|---|
| 操作 | 3 个客户端连接 → `transport.broadcast("test")` |
| 预期结果 | 3 个客户端均收到 `"test"` |

### TC-010-06 SPI 工厂自动发现

| 字段 | 值 |
|---|---|
| 操作 | `ServiceLoader.load(McpTransportFactory.class)` |
| 预期结果 | 能找到 `WebSocketTransportFactory`，`getType()=="websocket"` |

---

## TC-011 REST 适配器 — 端点发现

**对应任务**: #8
**模块**: `micro-mcp-adapter-rest`

### TC-011-01 @McpExpose 类的所有方法被发现

| 字段 | 值 |
|---|---|
| 前置条件 | 类 `UserController` 标注 `@McpExpose`，有 4 个 REST 方法 |
| 预期结果 | `discoverTools(config)` 返回 4 个 `ToolDefinition` |

### TC-011-02 @McpIgnore 排除特定方法

| 字段 | 值 |
|---|---|
| 前置条件 | `@McpExpose` 类中有 3 个方法，其中 1 个标 `@McpIgnore` |
| 预期结果 | 返回 2 个工具 |

### TC-011-03 @McpTool 方法被发现

| 字段 | 值 |
|---|---|
| 前置条件 | 方法标注 `@McpTool(name="custom_tool", description="自定义工具")` |
| 预期结果 | 发现 `ToolDefinition.name=="custom_tool"` |

### TC-011-04 @McpParam 描述参数

| 字段 | 值 |
|---|---|
| 前置条件 | 方法参数标注 `@McpParam(name="userId", required=true)` |
| 预期结果 | `inputSchema.required` 包含 `"userId"` |

### TC-011-05 OpenAPI 解析基础路径

| 字段 | 值 |
|---|---|
| 输入 | OpenAPI JSON 含 `GET /api/users` 和 `POST /api/users` |
| 预期结果 | 发现 2 个端点描述 |

### TC-011-06 OpenAPI 解析路径参数

| 字段 | 值 |
|---|---|
| 输入 | `GET /api/users/{id}`，参数 `id: {in: path, required: true}` |
| 预期结果 | `RestEndpointDescriptor.parameters[0].location == PATH`；`required==true` |

### TC-011-07 OpenAPI 解析查询参数

| 字段 | 值 |
|---|---|
| 输入 | `GET /api/users`，参数 `page: {in: query, required: false}` |
| 预期结果 | `parameters[0].location == QUERY`；`required==false` |

### TC-011-08 OpenAPI URL 不可达时的处理

| 字段 | 值 |
|---|---|
| 输入 | `openApiUrl="http://localhost:99999/nonexistent"` |
| 预期结果 | 抛出 `McpException` 或返回空列表（不崩溃） |

---

## TC-012 REST 适配器 — 工具命名规则

**对应任务**: #8

### TC-012-01 GET 无路径参数 → {resource}_list

| 输入 | 预期工具名 |
|---|---|
| `GET /api/users` | `users_list` |

### TC-012-02 GET 有路径参数 → {resource}_getById

| 输入 | 预期工具名 |
|---|---|
| `GET /api/users/{id}` | `users_getById` |

### TC-012-03 POST → {resource}_create

| 输入 | 预期工具名 |
|---|---|
| `POST /api/users` | `users_create` |

### TC-012-04 PUT 有路径参数 → {resource}_updateById

| 输入 | 预期工具名 |
|---|---|
| `PUT /api/users/{id}` | `users_updateById` |

### TC-012-05 DELETE 有路径参数 → {resource}_deleteById

| 输入 | 预期工具名 |
|---|---|
| `DELETE /api/users/{id}` | `users_deleteById` |

### TC-012-06 PATCH 有路径参数 → {resource}_patchById

| 输入 | 预期工具名 |
|---|---|
| `PATCH /api/users/{id}` | `users_patchById` |

### TC-012-07 多级路径取最后资源词

| 输入 | 预期工具名 |
|---|---|
| `GET /api/v1/admin/users` | `users_list` |

### TC-012-08 @McpToolSource namespace 作为前缀

| 字段 | 值 |
|---|---|
| 输入 | `@McpToolSource(namespace="admin")`，方法对应 `GET /api/users` |
| 预期结果 | 工具名为 `admin_users_list` |

---

## TC-013 REST 适配器 — HTTP 请求转发

**对应任务**: #8

### TC-013-01 GET 请求转发（无参数）

| 字段 | 值 |
|---|---|
| 前置条件 | Mock HTTP 服务器监听，`GET /api/users` 返回 `[{"id":1}]` |
| 操作 | 调用工具 `users_list`，arguments 为空 |
| 预期结果 | `ToolResult.content[0].text` 包含 `[{"id":1}]` |

### TC-013-02 GET 请求转发（路径参数替换）

| 字段 | 值 |
|---|---|
| 输入 | 工具 `users_getById`，arguments=`{"id":"42"}` |
| 预期结果 | 发出的 HTTP 请求路径为 `/api/users/42` |

### TC-013-03 GET 请求转发（查询参数）

| 字段 | 值 |
|---|---|
| 输入 | 工具含 QUERY 参数 `page`，arguments=`{"page":"2"}` |
| 预期结果 | 发出请求为 `/api/users?page=2` |

### TC-013-04 POST 请求转发（请求体）

| 字段 | 值 |
|---|---|
| 输入 | 工具 `users_create`，arguments=`{"name":"Alice","age":"30"}` |
| 预期结果 | HTTP POST body 为 `{"name":"Alice","age":"30"}`；Content-Type 为 `application/json` |

### TC-013-05 DELETE 请求转发

| 字段 | 值 |
|---|---|
| 输入 | 工具 `users_deleteById`，arguments=`{"id":"5"}` |
| 预期结果 | 发出 `DELETE /api/users/5`；响应返回 ToolResult |

### TC-013-06 HTTP 4xx 错误处理

| 字段 | 值 |
|---|---|
| 前置条件 | Mock 服务返回 404 |
| 预期结果 | `ToolResult.isError==true`；content 包含错误描述 |

### TC-013-07 HTTP 5xx 错误处理

| 字段 | 值 |
|---|---|
| 前置条件 | Mock 服务返回 500 |
| 预期结果 | `ToolResult.isError==true` |

### TC-013-08 连接超时处理

| 字段 | 值 |
|---|---|
| 前置条件 | `connectTimeout=100ms`；目标地址不可达 |
| 预期结果 | 抛出 `ToolInvocationException` 或返回 `isError==true` |

### TC-013-09 默认请求头被添加

| 字段 | 值 |
|---|---|
| 前置条件 | AdapterConfig.defaultHeaders=`{"X-App":"test"}` |
| 预期结果 | 每次 HTTP 请求均携带 `X-App: test` 头 |

---

## TC-014 REST 适配器 — 请求体处理

**对应任务**: #8

### TC-014-01 简单对象展平为顶层参数

| 字段 | 值 |
|---|---|
| 输入 | RequestBody 含 `name(string)`, `age(integer)` 两个原始类型字段 |
| 预期结果 | 工具 inputSchema 顶层有 `name` 和 `age` 两个参数（无 `requestBody` 包装） |

### TC-014-02 复杂对象包装为 requestBody 参数

| 字段 | 值 |
|---|---|
| 输入 | RequestBody 含嵌套对象字段 `address.city` |
| 预期结果 | 工具有单个 `requestBody: object` 参数 |

### TC-014-03 展平参数调用时正确组装请求体

| 字段 | 值 |
|---|---|
| 输入 | arguments=`{"name":"Alice","age":"30"}` |
| 预期结果 | HTTP body 为 `{"name":"Alice","age":30}`（类型转换正确） |

### TC-014-04 复杂对象调用时 requestBody 直接传递

| 字段 | 值 |
|---|---|
| 输入 | arguments=`{"requestBody":{"address":{"city":"Beijing"}}}` |
| 预期结果 | HTTP body 为 `{"address":{"city":"Beijing"}}` |

---

## TC-015 安全模块 — 认证

**对应任务**: #11
**模块**: `micro-mcp-security`

### TC-015-01 有效 API Key 认证通过

| 字段 | 值 |
|---|---|
| 前置条件 | ApiKeyStore 存有 key=`"valid-key"` |
| 输入 | MessageContext headers 含 `X-API-Key: valid-key` |
| 预期结果 | 返回有效 `SecurityContext`，`principal` 不为空 |

### TC-015-02 无效 API Key 认证失败

| 字段 | 值 |
|---|---|
| 输入 | `X-API-Key: invalid-key` |
| 预期结果 | 抛出 `AuthenticationException` |

### TC-015-03 缺少 API Key 认证失败

| 字段 | 值 |
|---|---|
| 输入 | headers 中无 `X-API-Key` |
| 预期结果 | 抛出 `AuthenticationException` |

### TC-015-04 有效 JWT Token 认证通过

| 字段 | 值 |
|---|---|
| 前置条件 | 使用正确密钥签发的 JWT，payload 含 `sub`, `roles` |
| 输入 | `Authorization: Bearer <valid_token>` |
| 预期结果 | `SecurityContext.principal == sub`；`roles` 正确提取 |

### TC-015-05 过期 JWT Token 认证失败

| 字段 | 值 |
|---|---|
| 输入 | `exp` 已过期的 JWT |
| 预期结果 | 抛出 `AuthenticationException` |

### TC-015-06 签名错误 JWT 认证失败

| 字段 | 值 |
|---|---|
| 输入 | 使用错误密钥签名的 JWT |
| 预期结果 | 抛出 `AuthenticationException` |

### TC-015-07 JWT Token 格式错误

| 字段 | 值 |
|---|---|
| 输入 | `Authorization: Bearer not.a.jwt` |
| 预期结果 | 抛出 `AuthenticationException` |

### TC-015-08 initialize 方法跳过认证

| 字段 | 值 |
|---|---|
| 输入 | 无认证信息；method=`initialize` |
| 预期结果 | AuthenticationFilter 不拦截，请求正常处理 |

### TC-015-09 ping 方法跳过认证

| 字段 | 值 |
|---|---|
| 输入 | 无认证信息；method=`ping` |
| 预期结果 | 不拦截，正常返回 |

### TC-015-10 tools/list 需要认证

| 字段 | 值 |
|---|---|
| 输入 | 无认证信息；method=`tools/list` |
| 预期结果 | 过滤器返回 `error.code == -32001` |

---

## TC-016 安全模块 — 授权

**对应任务**: #11

### TC-016-01 RBAC — 角色匹配精确工具名

| 字段 | 值 |
|---|---|
| 前置条件 | role `admin` → tools `["users_list","users_create"]` |
| 输入 | SecurityContext.roles=`["admin"]`；resource=`users_list` |
| 预期结果 | `authorize(...) == true` |

### TC-016-02 RBAC — 角色通配符匹配

| 字段 | 值 |
|---|---|
| 前置条件 | role `admin` → tools `["users_*"]` |
| 输入 | resource=`users_deleteById` |
| 预期结果 | `authorize(...) == true` |

### TC-016-03 RBAC — 无权限角色

| 字段 | 值 |
|---|---|
| 输入 | SecurityContext.roles=`["viewer"]`；resource=`users_create` |
| 前置条件 | `viewer` 角色只有 `users_list` 权限 |
| 预期结果 | `authorize(...) == false` |

### TC-016-04 ACL — 用户精确匹配工具列表

| 字段 | 值 |
|---|---|
| 前置条件 | user `alice` → tools `["users_list"]` |
| 输入 | principal=`alice`；resource=`users_list` |
| 预期结果 | `authorize(...) == true` |

### TC-016-05 ACL — 用户不在列表中

| 字段 | 值 |
|---|---|
| 输入 | principal=`alice`；resource=`users_delete` |
| 预期结果 | `authorize(...) == false` |

### TC-016-06 AuthorizationFilter 拦截 tools/call

| 字段 | 值 |
|---|---|
| 前置条件 | 用户无 `tools/call` 权限 |
| 输入 | method=`tools/call` |
| 预期结果 | 响应 `error.code == -32002` |

### TC-016-07 AuthorizationFilter 放行 tools/list

| 字段 | 值 |
|---|---|
| 输入 | method=`tools/list`（不受授权拦截）；用户已认证 |
| 预期结果 | 请求正常处理 |

### TC-016-08 resources/read 受授权检查

| 字段 | 值 |
|---|---|
| 前置条件 | 用户无资源读取权限 |
| 预期结果 | 响应 `error.code == -32002` |

---

## TC-017 安全模块 — 速率限制

**对应任务**: #11

### TC-017-01 FixedWindow — 窗口内未超限

| 字段 | 值 |
|---|---|
| 配置 | maxRequests=5，windowMs=1000 |
| 操作 | 调用 `tryAcquire(key)` 5 次 |
| 预期结果 | 5 次均返回 `true` |

### TC-017-02 FixedWindow — 超出限制

| 字段 | 值 |
|---|---|
| 操作 | 调用 6 次 |
| 预期结果 | 第 6 次返回 `false` |

### TC-017-03 FixedWindow — 窗口重置后可再次请求

| 字段 | 值 |
|---|---|
| 操作 | 达到限制 → 等待窗口时间 → 再次请求 |
| 预期结果 | 窗口重置后 `tryAcquire(key) == true` |

### TC-017-04 FixedWindow — getRetryAfterMs 返回剩余时间

| 字段 | 值 |
|---|---|
| 前置条件 | 窗口已满，剩余约 500ms |
| 预期结果 | `getRetryAfterMs(key)` 返回 `> 0` 且 `<= windowMs` |

### TC-017-05 FixedWindow — reset 重置计数

| 字段 | 值 |
|---|---|
| 操作 | 达到限制 → `reset(key)` → 再次 `tryAcquire` |
| 预期结果 | `tryAcquire == true` |

### TC-017-06 SlidingWindow — 精确滑动窗口计数

| 字段 | 值 |
|---|---|
| 配置 | maxRequests=3，windowMs=1000 |
| 操作 | t=0 发 2 次；t=600ms 发 1 次；t=700ms 发 1 次（第 4 次） |
| 预期结果 | t=700ms 时窗口内有 3 次（600ms 的 1 次 + 另外 2 次），第 4 次被拒绝 |

### TC-017-07 SlidingWindow — 过期记录自动清理

| 字段 | 值 |
|---|---|
| 操作 | 发 3 次请求 → 等待超出窗口 → 再发 3 次 |
| 预期结果 | 后 3 次均通过 |

### TC-017-08 RateLimitKeyStrategy — BY_SESSION

| 字段 | 值 |
|---|---|
| 输入 | 两个不同 sessionId 各发 maxRequests 次 |
| 预期结果 | 两个 session 独立计数，均通过 |

### TC-017-09 RateLimitKeyStrategy — BY_USER

| 字段 | 值 |
|---|---|
| 输入 | 同一 user 通过 2 个 session 发请求 |
| 预期结果 | 两个 session 共享同一 user 限额 |

### TC-017-10 RateLimitKeyStrategy — BY_TOOL

| 字段 | 值 |
|---|---|
| 输入 | 调用工具 A 超限后调用工具 B |
| 预期结果 | 工具 B 独立计数，不受工具 A 限制影响 |

### TC-017-11 RateLimitFilter 超限返回 -32003

| 字段 | 值 |
|---|---|
| 前置条件 | 速率限制器已达上限 |
| 预期结果 | `error.code == -32003`；`error.data.retryAfterMs > 0` |

---

## TC-018 安全模块 — 过滤器链

**对应任务**: #11

### TC-018-01 过滤器按 order 排序执行

| 字段 | 值 |
|---|---|
| 操作 | 注册 order=200、100、300 三个过滤器（记录执行顺序） |
| 预期结果 | 执行顺序为 100 → 200 → 300 |

### TC-018-02 认证失败时后续过滤器不执行

| 字段 | 值 |
|---|---|
| 前置条件 | AuthenticationFilter 认证失败 |
| 预期结果 | AuthorizationFilter 和 RateLimitFilter 不被调用 |

### TC-018-03 授权失败时速率限制过滤器不执行

| 字段 | 值 |
|---|---|
| 前置条件 | AuthorizationFilter 拒绝 |
| 预期结果 | RateLimitFilter 不被调用 |

### TC-018-04 全链通过后到达 MethodHandler

| 字段 | 值 |
|---|---|
| 前置条件 | 所有过滤器通过 |
| 预期结果 | MethodHandler 被调用，返回正常响应 |

---

## TC-019 服务器组装层

**对应任务**: #9
**模块**: `micro-mcp-server`

### TC-019-01 McpServerBuilder 最简构建

| 字段 | 值 |
|---|---|
| 操作 | `McpServer.builder().sseTransport(8080).build()` |
| 预期结果 | 返回 McpServer 实例，不抛异常 |

### TC-019-02 start() 后 isRunning() 为 true

| 字段 | 值 |
|---|---|
| 操作 | `server.start()` |
| 预期结果 | `server.isRunning() == true` |

### TC-019-03 stop() 后 isRunning() 为 false

| 字段 | 值 |
|---|---|
| 操作 | `server.start()` → `server.stop()` |
| 预期结果 | `server.isRunning() == false` |

### TC-019-04 getRegistry() 返回非空注册表

| 字段 | 值 |
|---|---|
| 操作 | `server.getRegistry()` |
| 预期结果 | 返回有效 McpRegistry 实例，不为 null |

### TC-019-05 restAdapter 发现工具自动注册

| 字段 | 值 |
|---|---|
| 前置条件 | Mock REST 服务暴露 3 个端点；`@McpExpose` 类已被扫描 |
| 操作 | `builder.restAdapter(baseUrl, "io.test").build().start()` |
| 预期结果 | `registry.listTools().size() == 3` |

### TC-019-06 多适配器同时注册

| 字段 | 值 |
|---|---|
| 操作 | 注册 2 个 restAdapter（各 2 个工具） |
| 预期结果 | `registry.listTools().size() == 4` |

### TC-019-07 serverName 和 serverVersion 传递给 InitializeHandler

| 字段 | 值 |
|---|---|
| 操作 | `builder.serverName("my-server").serverVersion("1.0")` |
| 预期结果 | `initialize` 响应中 serverInfo.name=="my-server" |

### TC-019-08 重复 start() 抛出异常

| 字段 | 值 |
|---|---|
| 操作 | `server.start()` → `server.start()` |
| 预期结果 | 第二次 `start()` 抛出 `McpException` 或忽略（文档明确一种行为） |

---

## TC-020 Standalone 启动器

**对应任务**: #10
**模块**: `micro-mcp-standalone`

### TC-020-01 --config 参数加载指定配置

| 字段 | 值 |
|---|---|
| 输入 | `--config /tmp/micro-mcp.yml` |
| 预期结果 | 使用指定配置启动，端口与文件中一致 |

### TC-020-02 --transport stdio 覆盖配置

| 字段 | 值 |
|---|---|
| 输入 | `--transport stdio`；配置文件 transport=sse |
| 预期结果 | 使用 Stdio 传输启动 |

### TC-020-03 无参数时自动搜索 classpath 配置

| 字段 | 值 |
|---|---|
| 前置条件 | classpath 有 `micro-mcp.yml` |
| 操作 | 无 CLI 参数启动 |
| 预期结果 | 正常启动，使用 classpath 配置 |

### TC-020-04 Shutdown Hook 正常停止服务器

| 字段 | 值 |
|---|---|
| 操作 | 模拟 JVM shutdown（`Runtime.halt` 前触发 hook） |
| 预期结果 | `server.stop()` 被调用，`isRunning()==false` |

### TC-020-05 配置文件不存在时打印错误退出

| 字段 | 值 |
|---|---|
| 输入 | `--config /nonexistent.yml` |
| 预期结果 | 打印错误信息到 stderr，退出码非 0 |

---

## TC-021 嵌入式 SDK

**对应任务**: #12
**模块**: `micro-mcp-sdk`

### TC-021-01 MicroMcp.start() 零配置启动

| 字段 | 值 |
|---|---|
| 前置条件 | classpath 有 `micro-mcp.yml`（port=8081） |
| 操作 | `MicroMcp.start()`（后台线程中调用，避免阻塞） |
| 预期结果 | 8081 端口正常监听 |

### TC-021-02 builder 编程式配置启动

| 字段 | 值 |
|---|---|
| 操作 | `MicroMcp.builder().port(8082).transport("sse").build().startAsync()` |
| 预期结果 | 8082 端口正常监听；主线程不阻塞 |

### TC-021-03 startAsync() 不阻塞主线程

| 字段 | 值 |
|---|---|
| 操作 | 记录 startAsync() 前后时间 |
| 预期结果 | 调用返回时间 < 1000ms（不等待服务器完全启动） |

### TC-021-04 stop() 停止服务并释放端口

| 字段 | 值 |
|---|---|
| 操作 | `startAsync()` → `stop()` → 尝试再次连接 |
| 预期结果 | `isRunning()==false`；端口不再监听 |

### TC-021-05 getServer() 返回底层 McpServer

| 字段 | 值 |
|---|---|
| 操作 | `instance.getServer()` |
| 预期结果 | 返回有效 McpServer，`getRegistry()` 可正常使用 |

### TC-021-06 scanPackages 配置被传递

| 字段 | 值 |
|---|---|
| 操作 | `MicroMcp.builder().scanPackages("io.test").port(8083).build().startAsync()` |
| 前置条件 | `io.test` 包含 `@McpExpose` 类（3 个端点） |
| 预期结果 | `getServer().getRegistry().listTools().size() == 3` |

---

## TC-022 集成测试 — SSE 完整 MCP 流程

**对应任务**: #13

### TC-022-01 initialize 握手

```
1. 启动 McpServer（SSE，8090 端口）
2. GET /mcp/sse → 获取 sessionId
3. POST {"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2024-11-05","clientInfo":{"name":"test"}}}
4. 从 SSE 流接收响应
```

**预期结果**: 响应含 `result.protocolVersion=="2024-11-05"`，`result.capabilities.tools` 存在

### TC-022-02 tools/list 列举工具

```
（接续 TC-022-01 的连接）
POST {"jsonrpc":"2.0","id":2,"method":"tools/list","params":{}}
```

**预期结果**: `result.tools` 为数组，含已注册工具

### TC-022-03 tools/call 执行工具

```
（注册 echo 工具：返回 arguments.msg）
POST {"jsonrpc":"2.0","id":3,"method":"tools/call","params":{"name":"echo","arguments":{"msg":"hello"}}}
```

**预期结果**: `result.content[0].text == "hello"`；`result.isError == false`

### TC-022-04 完整 CRUD 流程（含 REST 适配器）

```
1. 启动 Mock REST 服务（/api/users）
2. 启动 micro-mcp，restAdapter 指向 Mock 服务
3. tools/list → 验证 users_list / users_create 等工具存在
4. tools/call users_create → 验证 HTTP POST 被转发
5. tools/call users_list → 验证返回用户列表
6. tools/call users_deleteById → 验证 HTTP DELETE 被转发
```

**预期结果**: 全部步骤无错误响应

### TC-022-05 并发请求处理

```
同时发起 20 个 tools/call 请求（不同 sessionId）
```

**预期结���**: 全部在 5s 内返回正确响应，无死锁

---

## TC-023 集成测试 — REST 适配器端到端

**对应任务**: #13

### TC-023-01 @McpExpose 零代码注册并调用

```
1. 编写 UserController（@McpExpose，4 个方法）
2. 启动 micro-mcp（scanPackages 包含 UserController 所在包）
3. tools/list 验证 4 个工具存在
4. 分别调用每个工具验证 HTTP 转发正确
```

### TC-023-02 @McpIgnore 排除方法

```
1. UserController 有 5 个方法，其中 1 个 @McpIgnore
2. tools/list 验证只有 4 个工具
```

### TC-023-03 OpenAPI 发现并调用

```
1. 启动提供 /v3/api-docs 的服务
2. 配置 OpenApiDiscoveryStrategy
3. tools/list 验证按 OpenAPI 规格发现的工具
4. 调用工具验证 HTTP 转发
```

---

## TC-024 集成测试 — 安全链端到端

**对应任务**: #13

### TC-024-01 无 API Key 被拒绝

```
1. 启动 micro-mcp（security.enabled=true，apikey 认证）
2. 发送 tools/list（无认证头）
```

**预期结果**: 响应 `error.code == -32001`

### TC-024-02 有效 API Key 通过认证

```
1. 发送 tools/list（X-API-Key: valid-key）
```

**预期结果**: 正常返回工具列表

### TC-024-03 有效 Key 但无工具调用权限

```
1. 认证通过（apikey）
2. 发送 tools/call（用户无该工具权限）
```

**预期结果**: `error.code == -32002`

### TC-024-04 高频请求触发速率限制

```
1. maxRequests=5，windowMs=5000
2. 快速发送 6 次 tools/list
```

**预期结果**: 第 6 次返回 `error.code == -32003`，`data.retryAfterMs > 0`

### TC-024-05 initialize 和 ping 免认证

```
1. 安全启用（无 API Key）
2. 发送 initialize 和 ping
```

**预期结果**: 两个请求均正常响应，无 -32001 错误

---

## TC-025 集成测试 — Stdio 端到端

**对应任务**: #13

### TC-025-01 Stdio 完整 MCP 流程

```
1. 使用 PipedInputStream/PipedOutputStream 替换 System.in/System.out
2. 写入 initialize 请求（JSON + 换行）
3. 读取 stdout 响应
4. 写入 tools/list 请求
5. 读取响应
```

**预期结果**: 每条请求对应一条 JSON 响应，格式正确

### TC-025-02 Stdio 多行消息顺序保证

```
依次写入 10 条不同 id 的请求
```

**预期结果**: stdout 输出 10 条响应，id 与请求一一对应（顺序处理）

### TC-025-03 Stdio 日志不混入协议流

```
开启 DEBUG 日志级别
发送请求并读取 stdout
```

**预期结果**: stdout 每行均是合法 JSON（无日志文本混入）

---

## 测试覆盖矩阵

| 任务 | 单元测试编号 | 集成测试编号 | 覆盖场景数 |
|---|---|---|---|
| #2 核心领域模型 | TC-001-01~18 | — | 18 |
| #3 注解体系 | TC-002-01~10 | — | 10 |
| #4 配置系统 | TC-003-01~13 | — | 13 |
| #6 包扫描器 | TC-004-01~13 | — | 13 |
| #5 MCP 协议层 | TC-005-01~11, TC-006-01~06, TC-007-01~12 | TC-022-01~03 | 32 |
| #7 SSE 传输 | TC-008-01~10 | TC-022-01~05 | 15 |
| #14 Stdio/WS 传输 | TC-009-01~05, TC-010-01~06 | TC-025-01~03 | 14 |
| #8 REST 适配器 | TC-011-01~08, TC-012-01~08, TC-013-01~09, TC-014-01~04 | TC-023-01~03 | 32 |
| #11 安全模块 | TC-015-01~10, TC-016-01~08, TC-017-01~11, TC-018-01~04 | TC-024-01~05 | 38 |
| #9 服务器组装 | TC-019-01~08 | TC-022-04~05 | 10 |
| #10 Standalone | TC-020-01~05 | — | 5 |
| #12 嵌入式 SDK | TC-021-01~06 | — | 6 |
| **合计** | | | **206 个测试用例** |
