# 近期改动代码审查问题清单

> 审查时间：2026-08-26  
> 当前分支：`review-t0-completion-check`  
> 审查范围：近期 workspace diff（legacy/modern 兼容层、Streamable HTTP 双模式、SSE/Streamable HTTP session 关闭回调等）  
> 构建状态：`gradle build` 通过，相关模块测试通过。

## 修复状态

| # | 问题 | 状态 | 修复提交 |
|---|------|------|----------|
| 1 | YAML `protocolVersion` 被解析成日期 | ✅ 已修复 | `d3d7692` |
| 2 | 系统属性覆盖不支持 `long` | ✅ 已修复 | `1125788` |
| 3 | Streamable HTTP legacy POST 无限创建 session | ✅ 已修复 | `942e8ef` |
| 4 | `ModernProtocolHandler` 允许 legacy advertised version | ✅ 已修复 | `9304302` |
| 5 | `ProtocolVersion.parse` 不校验真实日历日期 | ✅ 已修复 | `bc6b89a` |
| 6 | SSE `POST /messages` 到未知 session 只返回 202 | ✅ 已修复 | `3730560` |
| 7 | Stdio / WebSocket transport 未回调 `onSessionClosed` | ✅ 已修复 | `fd92b46` |

---

## 结论速览

功能方向正确，新增测试覆盖较全，但仍有 4 个中等及以上问题需要修复。建议按下方优先级依次处理。

---

## 🔴 高优先级

### 1. YAML 配置会把 `protocolVersion` 解析成日期并篡改

- **位置**：`micro-mcp-config/src/main/java/io/micromcp/config/McpConfigLoader.java:117-127`
- **代码**：
  ```java
  Object raw = new Yaml(new SafeConstructor()).load(reader);
  ...
  McpServerConfig config = GSON.fromJson(GSON.toJsonTree(raw), McpServerConfig.class);
  ```
- **问题**：SnakeYAML 会把未加引号的 `2026-07-28` 解析成 `java.util.Date`，然后 Gson 默认又把它序列化成类似 `"Jul 28, 2026, 8:00:00 AM"` 的本地化字符串。这样 `server.protocolVersion` 就从正确的版本号变成了非法字符串。
- **后果**：
  - YAML 配置 modern 版本时，启动 `ModernProtocolHandler` 会因为版本无法解析而抛 `IllegalArgumentException`，服务器起不来。
  - 所有通过 YAML 加载、且未对日期型字符串加引号的字段都可能被污染。
- **建议修复**：加载 YAML 后把 `Date` 转回 `YYYY-MM-DD` 字符串，或者自定义 Constructor/ScalarResolver 禁用日期解析，或者至少对 `protocolVersion` 做后处理。

---

## 🟡 中优先级

### 2. 系统属性覆盖不支持 `long` 类型

- **位置**：`micro-mcp-config/src/main/java/io/micromcp/config/McpConfigLoader.java:204-221`
- **代码**：`convertValue` 只处理了 `String`、`int`、`boolean`、`List`，没有 `long`/`Long`。
- **问题**：`SecurityConfig.rateLimitWindowMs` 是 `long`，所以 `-Dmicro-mcp.security.rateLimitWindowMs=1000` 会被静默忽略。
- **建议修复**：在 `convertValue` 中增加 `long.class` / `Long.class` 分支。

### 3. Streamable HTTP 上无 Session Header 的 legacy POST 会无限创建 session

- **位置**：`micro-mcp-transport/src/main/java/io/micromcp/transport/streamablehttp/StreamableHttpTransport.java:222-234`
- **代码**：`ensureOrValidateSession` 在 `Mcp-Session-Id` 为空时直接 `UUID.randomUUID()` 并 `activeSessions.put(...)`。
- **问题**：任何带 `MCP-Protocol-Version: 2025-11-25` 但没带 `Mcp-Session-Id` 的 POST 都会新建一个 session。如果客户端只 POST、不 GET SSE、不发 DELETE，这些 session 永远不会被清理，存在内存泄漏风险。
- **建议修复**：
  - 只允许 `initialize` 自动创建 session；
  - 其他 legacy POST 必须携带已有 session，否则返回 404；
  - 或者给 session 增加 TTL / 过期清理机制。

### 4. `ModernProtocolHandler` 允许 advertised version 是 legacy 版本

- **位置**：`micro-mcp-protocol/src/main/java/io/micromcp/protocol/ModernProtocolHandler.java:25-30`
- **代码**：构造函数只校验 `ProtocolVersion.isSupported()`，没校验 era。
- **问题**：如果用户通过 `McpServerBuilder.protocolVersion("2025-11-25")` 把默认版本设成 legacy，`ModernProtocolHandler` 仍然能创建，并且会在 `server/discover` 里把 modern 客户端指向一个 legacy 版本号。
- **建议修复**：额外判断 `parsed.getEra() == ProtocolEra.MODERN`，否则抛 `IllegalArgumentException`。

---

## 🟢 低优先级 / 观察项

### 5. `ProtocolVersion.parse` 不校验真实日历日期

- **位置**：`micro-mcp-core/src/main/java/io/micromcp/core/ProtocolVersion.java:76`
- **代码**：只限制 `month 1-12`、`day 1-31`。
- **问题**：例如 `2026-02-31` 会被当作合法版本号。
- **建议修复**：使用 `java.time.LocalDate.parse(version, DateTimeFormatter.ISO_LOCAL_DATE)` 做严格校验。

### 6. SSE `POST /messages` 到未知 session 只返回 202，client 无法感知失败

- **位置**：`micro-mcp-transport/src/main/java/io/micromcp/transport/sse/SseTransport.java:256-295`
- **问题**：即使 `sessionId` 为空或对应 session 不存在，也直接返回 202 并异步丢弃消息。客户端收到 202 后以为成功，但实际上消息没地方投递。
- **建议修复**：在返回 202 前校验 session 是否存在，不存在时返回 404。

### 7. Stdio / WebSocket transport 仍未回调 `onSessionClosed`

- **位置**：
  - `micro-mcp-transport/src/main/java/io/micromcp/transport/stdio/StdioTransport.java`
  - `micro-mcp-transport/src/main/java/io/micromcp/transport/websocket/WebSocketTransport.java`
- **问题**：这两个 transport 在连接断开时还没有调用 `messageHandler.onSessionClosed()`，legacy 的 `McpProtocolHandler.sessionStates` 里可能会残留条目。
- **建议修复**：在各自的生命周期/断开逻辑里增加 `messageHandler.onSessionClosed(sessionId)` 回调。

---

## 修复顺序建议

1. 先修 **问题 1（YAML protocolVersion 日期篡改）**，因为它会直接导致 modern 模式无法启动。
2. 然后按顺序修 **问题 2、3、4**（系统属性 long、legacy POST session 泄漏、modern advertised version 校验）。
3. 最后处理 **问题 5、6、7**（日期校验、SSE 未知 session、stdio/websocket session 关闭回调）。
