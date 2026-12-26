# 工程约定（AGENTS.md）

「肃静」（`hush`）是 Minecraft **1.21.1 Fabric** 模组，代码根 `D:\pcl\FirstMob`。本文件是协作入口，只放定位、铁律、索引与必须记住的速查；规则细节在下列文档，正文不重复它们的内容。

## 0. 四条铁律（优先于下文）

1. **输出保持简练**：先给结论和「改了哪里、怎么验证的」，不复述过程、不贴整段日志、不重复需求。
2. **不清楚就先停下提问**：需求、数值、触发条件、边界值、验收口径有歧义时立即提问，不猜、不自行补全、不用「合理默认」代替确认，得到答复再动手。
3. **启动游戏前先说明**：跑 `runClient` / `runServer` 或用 PCL 启动验证前，先一句话说明即将执行的操作和是否需要协助（目的 **≤15 字**），说明后再启动。
4. **少说术语，用简单话说明**：少堆缩写、内部代号和行话（`P1-03`、`AttackBand` 这类只在必要时出现，并随手用一句白话解释）；能用常识词描述的行为就别用实现词。

四条与 [SPEC](docs/SPEC.md)、[PITFALLS](docs/PITFALLS.md) 同级，任何任务都不得跳过；展开见 [WORKFLOW §1](docs/agents/WORKFLOW.md#1-协作铁律) 与 [§2 提问与决策](docs/agents/WORKFLOW.md#2-提问与决策)。

## 1. 事实来源

| 要查什么 | 读哪里 |
| --- | --- |
| 行为、数值、生成、验收用例 | [SPEC](docs/SPEC.md)：§3 阶段与形态、§4 听觉、§5 攻击、§6 数值总表、§8 资源契约、§9 不变量、§10 验收、§11 已知限制、§12 村庄教室 |
| 红线的原因、踩过的坑、稳定编号 | [PITFALLS](docs/PITFALLS.md)：`P1-01`…`P8-10`，覆盖 SPEC §9 的约束并补充实现里的坑 |
| 注册 ID、Java 成员、Mixin、资源契约、稳定度 | [API](docs/API.md)：§2 ID、§3 接口、§4 资源、§5 兼容、§6 扩展、§7 排障 |
| 包职责、依赖方向、状态所有权、拆分阶段 | [ARCHITECTURE](docs/ARCHITECTURE.md) |
| 原版依赖的取舍、升级风险、破坏性变更与迁移 | [COUPLING](docs/COUPLING.md) · [BREAKING](docs/BREAKING.md) |
| 环境、镜像、两套游戏目录、冒烟复现、`gh`、CI、发版 | [DEV-ENV](docs/DEV-ENV.md) |
| 协作与自检、分支/PR/评审 | [WORKFLOW](docs/agents/WORKFLOW.md) · [GIT-PR](docs/agents/GIT-PR.md) |
| 编码规范、测试要求、验收流程与盲区 | [CODE-STYLE](docs/agents/CODE-STYLE.md) · [VERIFY](docs/agents/VERIFY.md) |
| 文档索引与维护规则 | [docs/README](docs/README.md) |
| 玩家向简介与玩法速览 | [README](README.md)（只做摘要） |

必读三份：改行为/数值/验收前读 SPEC；动代码前读 PITFALLS 对应分组；换机器、排查下载/登录/CI 读 DEV-ENV。

## 2. 项目速览

- 生物「姚永寿」（`hush:yao_yongshou`）+ 刷怪蛋；基类 `PathAwareEntity`（**不继承羊驼**）、普通寻路 + `RangedAttackMob` 吐口水；僵尸外形，刷怪蛋是单面平面模型。
- 四阶段按**当前血量**取档（80/60/30 三条线）；档位、护甲、增益与计时见 [SPEC §6 数值总表](docs/SPEC.md#6-数值总表)；击杀固定 500 点经验。
- 自然生成：普通平原村庄 80% 概率一间教室（占位模板 + `VillageClassroomMixin`），规则见 [SPEC §12](docs/SPEC.md#12-生成方式平原村庄教室)。
- 依赖 MC `1.21.1` / Loader `0.20.1` / Fabric API `0.116.17+1.21.1`，元数据 `>=1.21.1 <1.21.2`（未验证版本先拒载）；产物 `build/libs/hush-1.0.0-beta.1.jar`，版本取 `gradle.properties` 的 `version`，当前 `1.0.0-beta.1` 公开测试版。
- 许可：保留全部权利；仅允许从官方发布页下载使用未修改的原版构建物，其余权利保留。

## 3. 常用命令

```powershell
cd D:\pcl\FirstMob
$env:JAVA_HOME='D:\pcl\jdk-21'
$env:GRADLE_USER_HOME='D:\pcl\gradle_cache'

.\gradlew.bat build       # 编译 + 单测；不校验 JSON/语言键（CI 独立步骤）
.\gradlew.bat test        # 纯逻辑单测 82 条，不进游戏
.\gradlew.bat runClient   # 开发客户端，日志 run/logs/latest.log
```

- 首次构建要下载依赖，出现 `Downloading` 不要中断；只跑某个包用 `.\gradlew.bat test --tests "com.example.hush.combat.*"`，结果可疑时 `.\gradlew.bat clean build`。
- 手工验 jar：复制到 `D:\pcl\.minecraft\versions\1.21.1-Fabric 0.20.1_mod\mods\` 再用 PCL 启动该实例；与 `run/` 是两套目录，不要混用。
- 服务端冒烟（`runServer` + 假玩家 23 项）见 [DEV-ENV §5](docs/DEV-ENV.md#5-本地复现服务端冒烟)；单测分布见 [DEV-ENV §4](docs/DEV-ENV.md#4-常用命令)。
- 记录改动：`python ci\changelog.py new docs "改了什么"` 写一个 `changelog.d/` 片段，`python ci\changelog.py notes` 预览。

## 4. 代码结构

| 路径 | 职责 |
| --- | --- |
| `entity/` | 实体编排、口水实体、穿甲伤害源、`TeleportSearch`、`goal/` 下 6 个 AI 目标 |
| `combat/` | 纯数值、几何与状态机：`CombatProfile`、`AttackBand`、`SonicCycle`、`GazeWatch`、`ArmorPiercing`、`SonicBarrage`、`DashState`、`ClearArea`、`ClearCooldown` |
| `hearing/` | `AngerLedger`：愤怒、挑衅者资格、配对窗口、衰减 |
| `visual/` · `spawn/` | Boss 血条与粒子 · `ClassroomPolicy`、`ClassroomStructure` |
| `mixin/` · `registry/` | 三个 Mixin · `ModEntities`、`ModItems`、`ModSounds` |
| `src/test/…` · `src/client/…` | 纯逻辑 JUnit · 客户端入口、模型、渲染器 |

依赖方向 `client → registry → entity → combat / hearing / visual / mixin`，底层不得反向引用实体；实体只做「编排 + 状态持有」，规则放进可单测的纯逻辑类。逐文件职责见 [ARCHITECTURE §2](docs/ARCHITECTURE.md#2-包结构)，约束见 [CODE-STYLE](docs/agents/CODE-STYLE.md)。

## 5. 硬约束索引

完整内容（约束 + 原因 + 验收编号）在 [PITFALLS](docs/PITFALLS.md)；行为口径以 [SPEC §9 不变量](docs/SPEC.md#9-不变量) 为准。动代码前先过一遍与本次改动相关的行：

| 主题 | 条目 | 一句话红线 | SPEC §9 |
| --- | --- | --- | --- |
| 索敌与反击 | P1-01～09 | `targetSelector` 恒空、反击只由 `damage()` 计数；同类永不接受；阶段 2+ 只从挑衅者中索敌，不回退 `nearestPlayer()`；自身或目标失效时只许清空 | 1、2、5、22 |
| 攻击档位与伤害 | P2-01～10 | ≤5 格不生成口水；口水/近战 `scaling: never`；部分穿甲只用 `YaoArmorPiercingDamageSource`，不得拆两次 `damage()` | 3、4、6、9、10 |
| 阶段、属性与增益 | P3-01～09 | 护甲 5/10/15/20 每 tick 按档重算并比较 `getBaseValue()`；近战读最终 `GENERIC_ATTACK_DAMAGE`；600 tick 退回、1200 tick 冷却、200 tick 脱战回血不可改 | 11～13、18 |
| 听觉与挑衅者 | P4-01～11 | 单一愤怒入口（振动为主、音效仅补缺失）；`clearHearing()` 不得清 `provokers`；离线/旁观保留、死亡即清、不写 NBT | 14～17、21～22 |
| 注视、跟随与传送 | P5-01～04 | 每 5 tick 用 `RaycastContext.ShapeType.COLLIDER` 采样遮挡；冒烟世界必须 `level-type=minecraft:flat`；3×3 足迹不出世界边界 | — |
| 表现、资源与元数据 | P6-01～07 | 音效事件用 `{"type": "event"}` 转发；刷怪蛋模型不能写 `item/generated`；版本区间 `>=1.21.1 <1.21.2` | 8 |
| 村庄教室 | P7-01～05 | 每村只掷一次概率；确认教室进入 `children` 后才 `markBuilt`；每村最多一间，不覆盖原版池文件 | 19、20 |
| 无伤声波、入场清场与冲刺 | P8-01～10 | 无伤声波按阶段阈值（阶段 1 60/50、阶段 2 50/40、阶段 3 40/30、阶段 4 30/20 秒）触发与升级，阈值取计时开始时阶段；主动放弃目标立即清零；入场清场 5³/7³ 各 900 tick 冷却；冲刺 18 点中 10 点穿甲，清障不得挖脚下或穿墙 | 23～28 |

## 6. 提交前自检

五项全过才提交，细则见 [WORKFLOW](docs/agents/WORKFLOW.md)：① `build` 通过且单测未减少（当前 82 条）；② `git status` 只含本次任务的文件；③ 已补 `changelog.d/` 片段（不读、不改 `CHANGELOG.md`）；④ PR 正文写了「没验证什么」；⑤ 新增或编辑后的 PR 描述末尾有官方 DSH 徽章。

## 7. 验证与提交

验收流程、进游戏步骤、自动化覆盖不到的项目见 [VERIFY](docs/agents/VERIFY.md)；分支命名、提交类型、PR 正文、评审与合并见 [GIT-PR](docs/agents/GIT-PR.md)；行为改动的顺序（先 SPEC、再代码、最后片段）与同步映射见 [docs/README §维护规则](docs/README.md#3-维护规则)。
