# 文档索引

本目录存放模组的**规范类文档**；面向玩家的简介在仓库根 [README](../README.md)，AI/协作者的工程入口是根目录 [AGENTS](../AGENTS.md)，工程流程细节在 [agents/](agents/) 子目录。

## 1. 文档地图

| 文档 | 内容 | 主要读者 |
| --- | --- | --- |
| [README](../README.md) | 模组简介、玩法速览、构建与安装 | 玩家 / 使用者 |
| [SPEC](SPEC.md) | 行为规范（唯一事实来源）：四阶段、索敌、攻击与穿甲、数值表、不变量、验收用例、资源契约、村庄教室 | 策划 / 测试 / 开发者 |
| [API](API.md) | 接口：注册 ID、Java 成员、Mixin、资源契约、稳定度、扩展指南、排障表 | 二次开发 / 维护者 |
| [COUPLING](COUPLING.md) | 原版依赖盘点：逐项必要性判断、解除方案、仍需保留的理由、升级风险 | 维护者 / 升级前评估 |
| [ARCHITECTURE](ARCHITECTURE.md) | 架构与拆分：包职责、依赖方向、状态所有权、演进阶段、测试分层 | 开发者 / 迭代排期 |
| [BREAKING](BREAKING.md) | 破坏性变更与兼容记录：影响面、迁移方式 | 所有使用者 |
| [PITFALLS](PITFALLS.md) | SPEC §9 的展开：按主题的约束、原因、踩坑与稳定编号（`P1-01`…`P8-10`） | 开发者 / 维护者 |
| [DEV-ENV](DEV-ENV.md) | 开发环境：JDK/缓存/镜像、两套游戏目录、冒烟复现、`gh` 与 CI、发版、故障排查 | 协作者 / 换机排障 |
| [AGENTS](../AGENTS.md) | 工程入口：事实来源索引、项目速览、常用命令、代码结构、硬约束索引、提交自检 | 协作者 / AI |
| [agents/WORKFLOW](agents/WORKFLOW.md) | 协作铁律、提问边界、范围控制、提交前五项自检、改动顺序 | 协作者 / AI |
| [agents/GIT-PR](agents/GIT-PR.md) | 分支与提交信息、PR 正文与 DSH 徽章、评审与合并、周更发布 | 协作者 |
| [agents/CODE-STYLE](agents/CODE-STYLE.md) | 编码规范、调试开关、测试要求（分层原则在 ARCHITECTURE） | 开发者 / AI |
| [agents/VERIFY](agents/VERIFY.md) | 验证顺序、手工回归要点、服务端冒烟、自动化盲区 | 测试 / 提交者 |
| [CHANGELOG](../CHANGELOG.md) | 版本变更（发版脚本生成，平时不读） | 发版人 |
| [changelog.d/README](../changelog.d/README.md) | 变更片段的命名、类型与写法 | 提交者 |

## 2. 阅读顺序

1. 只想玩：读 [README](../README.md) 的「快速开始」与「玩法速览」。
2. 想改行为/数值：读 [SPEC](SPEC.md) 的状态机与数值总表，再动代码。
3. 想接 API/改资源：读 [API](API.md) 的稳定度分级与资源契约。
4. 要提交代码：[AGENTS](../AGENTS.md) → [WORKFLOW](agents/WORKFLOW.md)（自检）→ [VERIFY](agents/VERIFY.md)（验收）→ [GIT-PR](agents/GIT-PR.md)（提交与 PR）；对照 [CODE-STYLE](agents/CODE-STYLE.md)，涉及具体红线再查 [PITFALLS](PITFALLS.md)。
5. 要评估依赖或升级：读 [COUPLING](COUPLING.md) 的盘点表与升级风险。
6. 要改动结构：读 [ARCHITECTURE](ARCHITECTURE.md) 的包职责与阶段划分。
7. 环境、镜像、冒烟复现、CI 或发版出问题：读 [DEV-ENV](DEV-ENV.md)。

## 3. 维护规则

- **单一事实来源**：行为与数值以 SPEC 为准；接口与 ID 以 API 为准；约束的原因以 PITFALLS 为准；环境与命令细节以 DEV-ENV 为准；工程流程以 `agents/` 为准；README 只做摘要，AGENTS 只做索引，不重复细节。
- **README 顶部徽章区**：标题 `# 肃静（Hush）` 之后、正文之前常驻顶部徽章区（不是按第几行硬编码）。顶部一组为 CI 状态（build）与官方 DSH 链接徽章，DSH 徽章必须与 CI 状态并列，不得删除、重绘、改色或替换链接；其下一组为 Releases、开发状态、Minecraft、Fabric Loader、Fabric API、Java、运行环境与许可徽章，统一使用 flat-square；静态数值必须与「支持的版本」「许可」同步，Releases 使用 Shields 动态版本、不得写死。后续修改 README 时必须保留该徽章区。每个新增或编辑后的 PR 描述末尾也要附同一官方 DSH 徽章，统一格式见 [GIT-PR §3](agents/GIT-PR.md#3-pr-正文)。
- **同改同测**：改行为先改 SPEC、再改代码、最后补 `changelog.d/` 片段（不读、不手改 `CHANGELOG.md`）；完整映射见下表。
- **数值引用常量名**：表格里写 `SONIC_RANGE` 这类常量名和当前值，避免出现"文档 40、代码 32"的漂移。
- **链接可点**：文档之间用相对路径互相引用，标题锚点保持稳定（改标题时同步目录与锚点，含 `agents/` 下四份）。
- **语言**：正文用简体中文；ID、类名、方法签名、JSON 字段保持英文原文。
- **验收可执行**：SPEC 的验收用例必须能照做，新增规则时补用例，而不是只改描述。

### 改动 → 同步

| 改动 | 同步到 |
| --- | --- |
| 行为、数值、状态机 | [SPEC](SPEC.md) + `changelog.d/` 片段 |
| 注册 ID、资源键、Java 入口 | [API](API.md) + `changelog.d/` 片段 |
| 包结构、职责划分、状态所有权 | [ARCHITECTURE](ARCHITECTURE.md) + [AGENTS §4](../AGENTS.md#4-代码结构)；编码约定改到 [CODE-STYLE](agents/CODE-STYLE.md) |
| 新增/解除原版依赖 | [COUPLING](COUPLING.md)；真正解除时再登记 [BREAKING](BREAKING.md) |
| 破坏性变更（存档、指令、数据包、二次开发） | [BREAKING](BREAKING.md) + `changelog.d/` 片段 |
| 用户可见玩法、已知限制 | [README](../README.md) |
| 新增或推翻一条硬约束 | [PITFALLS](PITFALLS.md)（新编号）+ [AGENTS §5](../AGENTS.md#5-硬约束索引) |
| 协作方式、提问边界、自检项 | [WORKFLOW](agents/WORKFLOW.md) |
| 分支、提交信息、PR 与徽章、发版要求 | [GIT-PR](agents/GIT-PR.md) |
| 编码规范、调试开关、测试要求 | [CODE-STYLE](agents/CODE-STYLE.md) |
| 验证流程、验收盲区 | [VERIFY](agents/VERIFY.md) |
| 环境、命令、镜像、CI | [DEV-ENV](DEV-ENV.md) |

发版、片段合并与「发布说明质量」规则只在 [DEV-ENV §10](DEV-ENV.md#10-发版与发布说明) 维护。
