# 编码与结构（CODE-STYLE）

本文件是 [AGENTS](../../AGENTS.md) 的编码细则：分层原则、代码规范与测试要求。包职责与状态所有权以 [ARCHITECTURE](../ARCHITECTURE.md) 为准，行为数值以 [SPEC](../SPEC.md) 为准，红线原因见 [PITFALLS](../PITFALLS.md)。

## 1. 结构与分层

分层原则（单一职责、依赖单向、纯逻辑可单测、一步一提交）与「小于 40 行/单调用点不拆类」只在 [ARCHITECTURE §1](../ARCHITECTURE.md#1-原则)、[§5](../ARCHITECTURE.md#5-不做的事) 维护，此处不重复。落地只剩一条：新规则进纯逻辑类（`combat/`、`hearing/` 等）并补测试，实体只调用。

- 状态持有者见 [ARCHITECTURE §3](../ARCHITECTURE.md#3-状态所有权)，拆分阶段见 [§4](../ARCHITECTURE.md#4-本次拆分状态)；新增或解除原版依赖先登记 [COUPLING](../COUPLING.md)。

## 2. 代码规范

1. **缩进用 Tab**（不用空格）。
2. **阈值、时长先定在类顶部常量**，方法内不写裸数字；引用常量名而不是复制数值。
3. **日志一律走 `debug(...)`**，不用 `LOGGER.info`。
4. **调试开关**：
   - `runServer`：环境变量 `HUSH_DEBUG=1` 或 `-Phush.debug=true`（只认 `1` / `true`）；
   - 其他运行方式：JVM 参数 `-Dhush.debug=true`。
5. **Mixin 回调**方法名用 `hush$` 前缀；注入点与描述符要求见 [API §3.8](../API.md#38-mixin)。
6. **资源 ID 一律 `Hush.id(...)`**，不手写 `hush:` 字符串前缀。
7. **无 linter / 格式化任务**：以上靠手工保证，PR 评审时检查。
8. **版本元数据**：`fabric.mod.json` 的 `minecraft` 保持 `>=1.21.1 <1.21.2`，Mixin `required: true`、描述符用字符串；不要用它宣称兼容 1.21.2+（见 [PITFALLS P6-06](../PITFALLS.md) 与 [API §5](../API.md#5-稳定度与兼容性)）。

## 3. 测试

- 新增或修改纯逻辑类必须补 JUnit；总数不得减少（当前 80 条 / 12 个类，逐类分布见 [DEV-ENV §4](../DEV-ENV.md#4-常用命令)）。
- 分布与运行命令只在 [DEV-ENV §4](../DEV-ENV.md#4-常用命令) 维护，不在此重复。
- 覆盖边界与缺口见 [ARCHITECTURE §6](../ARCHITECTURE.md#6-测试覆盖与边界)；Minecraft 类型、Mixin 实际结算、真实传送与 Jigsaw 放置不在单测范围，按 [VERIFY](VERIFY.md) 验收。
- 数值变更要能指出 SPEC 章节与验收编号（A1～A39、G1～G7），不能只改断言迎合实现。

## 4. 落地检查

- 改行为/数值：SPEC → 代码 → `changelog.d/` 片段；改 ID/资源键：同步 API。
- 新增硬约束：先写 [PITFALLS](../PITFALLS.md) 并编号，再在 [AGENTS §5](../../AGENTS.md#5-硬约束索引) 补一行。
- 调试输出的开关与日志文案属于「内部」稳定度，可自由调整；ID、字幕键、入口类名属于「稳定」，改名按破坏性变更处理（见 [API §5](../API.md#5-稳定度与兼容性)）。
