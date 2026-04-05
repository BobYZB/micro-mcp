# Test Review Skill

Use this skill after writing test cases and before committing them, to catch common test errors.

## When to Use

Invoke `/test-review` immediately after finishing a batch of test cases, before running or committing them.

## Known Error Patterns (从实际错误中总结)

### Pattern 1 — 对"无值"的表示形式做了未经确认的假设

**典型错误**：
```java
// 断言 string 类型的 JsonSchema 没有 properties
assertNull(schema.getProperties()); // ❌ 假设无值 = null
```

**错误原因**：
测试假设"没有属性时返回 null"，但实现可能选择返回空集合（`{}`/`[]`）以避免调用方 NPE。
`null` vs 空集合是一个设计决策，如果没有在需求或设计文档中明确，测试就不应该假设。

**检查方式**：
找出所有 `assertNull(obj.getXxx())` 断言，逐一问：
- 设计文档是否明确说明"无值时返回 null"？
- 还是仅说"该字段可选"——如果是后者，实现可能返回空集合

**修正方式**：
- 若期望"无值 = null"：在设计文档中写明，然后保留 assertNull
- 若期望"无值 = 空集合"：改为 `assertTrue(obj.getXxx().isEmpty())`
- 若不确定：在设计文档中补充约定后再写测试

---

### Pattern 2 — 带着疑问继续写，留下自相矛盾的断言

**典型错误**：
```java
PromptArgument arg = PromptArgument.builder()
        .name("format")
        .description("Output format")  // ← 明确设置了 description
        .required(false)
        .build();

// 却断言 description 为 null ❌（自相矛盾）
assertNull(arg.getDescription()); // description is optional... wait check spec
```

**错误原因**：
写测试时发现对某个细节有疑问（description 是否可选），没有停下来确认，而是带着疑问继续写，结果产生了逻辑自相矛盾的断言（既设置了值，又断言它是 null）。

**检查方式**：
- 搜索测试代码中的 `TODO`、`FIXME`、`// wait`、`// check`、`// ???` 等注释——这些是"带着疑问继续写"的信号
- 检查每个断言：断言的值是否与上方的构建/设置代码一致？

**修正方式**：
- 遇到疑问立即停下，通过 AskUserQuestion 或查阅设计文档确认
- 确认后再写断言，不留模糊注释

---

### Pattern 3 — 测试期望与实现行为不一致（预防）

**潜在场景**：
- 期望抛出 `IllegalArgumentException`，但实现抛出 `NullPointerException`
- 期望返回 `Collections.emptyList()`，但实现返回 `null`
- 期望 `equals` 比较，但实现用引用比较

**检查方式**：
- 所有 `@Test(expected = XxxException.class)`：确认是否与设计约定的异常类型一致
- 所有集合类断言：明确是检查 `null` 还是 `isEmpty()`
- 所有对象相等断言：确认是值比较还是引用比较

---

## Review Checklist

在提交测试用例前，逐条检查：

```
[ ] 1. 所有 assertNull 断言：设计文档是否明确"无值 = null"？
        若文档未说明 → 改为 isEmpty() 或先确认设计再写
[ ] 2. 搜索注释关键词：TODO / FIXME / wait / check / ??? / 疑问
        有疑问注释 → 停下确认，不允许带疑问提交
[ ] 3. 每个断言与其上方的构建代码对照：断言的期望值与设置的值是否一致？
[ ] 4. 所有异常测试：期望的异常类型是否与设计约定一致？
[ ] 5. 所有集合断言：null 检查 vs 空集合检查是否与设计一致？
[ ] 6. 边界值断言：空字符串、零值、负数等是否覆盖且期望值正确？
```

## Workflow

1. 完成一批测试用例后，先不运行，先过一遍上述 checklist
2. 发现任何疑问 → 立即用 AskUserQuestion 确认，不带疑问继续
3. Checklist 全部通过后，再提交测试用例
4. 运行测试：若出现实现层修复无法解决的失败（测试本身逻辑错误），必须经用户确认才能修改测试
