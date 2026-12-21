# 文档索引

本目录存放模组的**规范类文档**；面向玩家的简介、历史与工程约定仍在仓库根目录。

| 文档 | 内容 | 主要读者 |
| --- | --- | --- |
| [README](../README.md) | 模组简介、玩法速览、构建与安装 | 玩家 / 使用者 |
| [SPEC](SPEC.md) | 行为规范：四阶段、索敌、攻击与穿甲、数值表、验收用例 | 策划 / 测试 / 开发者 |
| [API](API.md) | 接口：注册 ID、Java 成员、Mixin、资源契约、稳定度 | 二次开发 / 维护者 |
| [COUPLING](COUPLING.md) | 原版依赖盘点：逐项必要性判断、解除方案、仍需保留的理由 | 维护者 / 升级前评估 |
| [ARCHITECTURE](ARCHITECTURE.md) | 架构与拆分：包职责、依赖方向、演进阶段与验收 | 开发者 / 迭代排期 |
| [BREAKING](BREAKING.md) | 破坏性变更与兼容记录：影响面、迁移方式 | 所有使用者 |
| [AGENTS](../AGENTS.md) | 工程入口：协作铁律、事实来源、项目速览、命令、代码结构、硬约束速查、验证、Git/PR、文档维护 | 协作者 / AI |
| [PITFALLS](PITFALLS.md) | 硬约束与踩坑全量：按主题的约束、原因、验收编号与条目 ID（`P1-01`…） | 开发者 / 维护者 |
| [DEV-ENV](DEV-ENV.md) | 开发环境细节：JDK/缓存/镜像、两套游戏目录、冒烟复现、`gh` 与 CI 配置、故障排查 | 协作者 / 换机排障 |
| [AUDIT-P0](AUDIT-P0.md) | 巡检 P0 的根因、修复内容与仍需实机复核的验收项 | 维护者 |
| [CHANGELOG](../CHANGELOG.md) | 版本变更（发版脚本生成，平时不读） | 发版人 |

## 阅读顺序

1. 只想玩：读 [README](../README.md) 的「快速开始」与「玩法速览」。
2. 想改行为/数值：读 [SPEC](SPEC.md) 的状态机与数值总表，再动代码。
3. 想接 API/改资源：读 [API](API.md) 的稳定度分级与资源契约。
4. 要提交代码：读 [AGENTS](../AGENTS.md) 的「协作铁律」「硬约束速查」「验证流程」「Git/PR 约定」，改动涉及具体规则时再查 [PITFALLS](PITFALLS.md)。
5. 要评估依赖或升级：读 [COUPLING](COUPLING.md) 的盘点表与升级风险。
6. 要改动结构：读 [ARCHITECTURE](ARCHITECTURE.md) 的包职责与阶段划分。
7. 环境、镜像、冒烟复现或 CI 出问题：读 [DEV-ENV](DEV-ENV.md)。

## 维护规则

- **单一事实来源**：行为与数值以 SPEC 为准；接口与 ID 以 API 为准；README 只做摘要，不重复细节。
- **README 顶部徽章区**：标题 `# 肃静（Hush）` 之后、正文之前常驻顶部徽章区（不是按第几行硬编码）。顶部一组为 CI 状态（build）与官方 DSH 链接徽章，DSH 徽章必须与 CI 状态并列，不得删除、重绘、改色或替换链接；其下一组为 Releases、开发状态、Minecraft、Fabric Loader、Fabric API、Java、运行环境与许可徽章，统一使用 flat-square；静态数值必须与「支持的版本」「许可」同步，Releases 使用 Shields 动态版本、不得写死。后续修改 README 时必须保留该徽章区。每个新增或编辑后的 PR 描述末尾也要附同一官方 DSH 徽章，统一格式见 [AGENTS §8](../AGENTS.md#8-gitpr-约定)。
- **同改同测**：改行为 → 先改 SPEC，再改代码，最后补 `changelog.d/` 片段（不读、不手改 `CHANGELOG.md`）；改 ID/资源键 → 同步 API 与片段；改用户可见功能 → 同步 README 与片段。
- **数值引用常量名**：表格里写 `SONIC_RANGE` 这类常量名和当前值，避免出现"文档 40、代码 32"的漂移。
- **链接可点**：文档之间用相对路径互相引用，标题锚点保持稳定（改标题时同步目录与锚点）。
- **语言**：正文用简体中文；ID、类名、方法签名、JSON 字段保持英文原文。
- **验收可执行**：SPEC 的验收用例必须能照做，新增规则时补用例，而不是只改描述。

### 改动 → 同步

| 改动 | 同步到 |
| --- | --- |
| 行为、数值、状态机 | [SPEC](SPEC.md) + `changelog.d/` 片段 |
| 注册 ID、资源键、Java 入口 | [API](API.md) + `changelog.d/` 片段 |
| 包结构、职责划分、状态所有权 | [ARCHITECTURE](ARCHITECTURE.md) + [AGENTS §5](../AGENTS.md#5-代码结构) |
| 新增/解除原版依赖 | [COUPLING](COUPLING.md)；真正解除时再登记 [BREAKING](BREAKING.md) |
| 破坏性变更（存档、指令、数据包、二次开发） | [BREAKING](BREAKING.md) + `changelog.d/` 片段 |
| 用户可见玩法、已知限制 | [README](../README.md) |
| 新增或推翻一条硬约束 | [PITFALLS](PITFALLS.md)（新编号）+ [AGENTS §6](../AGENTS.md#6-硬约束速查) |
| 环境、命令、镜像、CI | [DEV-ENV](DEV-ENV.md) |

发版时才由 `python ci/changelog.py release --version X --write` 把片段合并进 `CHANGELOG.md`，`CHANGELOG.md` 是生成物，平时不读也不改。当前 `1.0.0-beta.1` 的发布正文是历史累积的原始片段、含中间阶段数据，以根目录当前 [README](../README.md)/[SPEC](SPEC.md)/[API](API.md) 为准；未来发版必须从片段整理面向用户的说明，不再用累积旧条目堆叠。巡检两项 P0 的修复与验收状态记录在 [AUDIT-P0](AUDIT-P0.md)，自动检查通过不等于已完成实机数值复核。
