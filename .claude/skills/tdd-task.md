# TDD Task Workflow Skill

Use this skill to execute a single development task following the strict TDD workflow.

## When to Use

Invoke `/tdd-task` whenever starting any development task. This skill enforces the mandatory workflow:

**明确需求 → 写测试用例 → 提交测试 → 开发实现 → 运行测试 → 全部通过**

## Strict Rules

1. **每次只执行一个任务** — Do not start a second task until the current one is fully complete (all tests passing and committed).
2. **测试用例不可修改** — Once tests are committed, they CANNOT be modified during the implementation phase. If a test seems wrong, STOP and ask the user for confirmation before touching it.
3. **全部用例必须通过** — Implementation is not complete until every test passes. No exceptions.

## Workflow Steps

### Step 1 — 明确需求 (Clarify Requirements)

Before writing any code or tests:
- Read `design/spec.md` and `design/plan.md` for context
- State clearly what the task is and what the acceptance criteria are
- List any ambiguities and resolve them with the user via AskUserQuestion
- Do NOT proceed to Step 2 until requirements are fully understood and confirmed

### Step 2 — 编写测试用例 (Write Test Cases)

Write **complete** test cases covering ALL scenarios:
- Happy path（正常流程）
- Edge cases（边界条件）
- Error handling（异常处理）
- Boundary conditions（边界值）

Requirements:
- Tests go in the appropriate module under `src/test/java/`
- Follow existing test conventions in the project
- Use JUnit 4 (compatible with Java 21)
- Tests must compile but are expected to FAIL at this stage (no implementation yet)
- Run `/test-review` checklist on all test cases before presenting to user
- Present the test cases to the user for review before committing

### Step 3 — 提交测试用例 (Commit Test Cases)

After user reviews and approves the test cases:
- Commit ONLY the test files
- Commit message format: `test: add test cases for <task-name>`
- Do NOT include any implementation code in this commit

### Step 4 — 开发实现 (Implement Code)

Now write the production code to make the tests pass:
- Follow the architecture in `design/plan.md`
- Java 21 compatible, no Spring
- No wildcard imports — import specific classes only
- Do NOT modify any test files in this phase
- If you discover a test is incorrect, STOP and ask the user for confirmation before making any changes

### Step 5 — 运行测试 (Run Tests)

Run the tests for the affected module:
```
./gradlew :<module>:test
```

### Step 6 — 验证通过 / 处理失败 (Verify or Fix)

- If **all tests pass**: proceed to commit the implementation (Step 7)
- If **any test fails**:
  - Analyze the failure
  - Fix the implementation (NOT the tests)
  - If the failure reveals a genuine bug in the test, STOP and ask the user before modifying any test
  - Re-run tests and repeat until all pass

### Step 7 — 提交实现代码 (Commit Implementation)

Commit only implementation files (no test modifications):
- Commit message format: `feat: implement <task-name>`

## Summary Checklist

```
[ ] Step 1: 需求已明确，无歧义
[ ] Step 2: 测试用例已编写，覆盖所有场景
[ ] Step 3: 测试用例已提交（仅测试文件）
[ ] Step 4: 实现代码已完成（未修改测试）
[ ] Step 5: 测试已运行
[ ] Step 6: 全部测试通过
[ ] Step 7: 实现代码已提交
```
