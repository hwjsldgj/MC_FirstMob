# 工程约定（AGENTS.md）

## 1. 项目与必读

「肃静」（`hush`）是 Minecraft **1.21.1 Fabric** 模组（Java 21 / Gradle 9.4.0 / Fabric Loom 1.15.5），代码根目录 `D:\pcl\FirstMob`；改动前必读本页的协作铁律与硬约束，行为细节以 [docs/SPEC.md](docs/SPEC.md) 为准，约束原因见 [docs/PITFALLS.md](docs/PITFALLS.md)。

## 2. 协作铁律

- **输出简练**：先给结论和「改了哪里、怎么验证的」，不复述过程、不堆背景；细节等被问再展开。
- **不清楚就停下来问**：需求、数值、触发条件、边界值、验收口径有任何歧义时立即提问；不猜测，不自行补全，不用「合理默认」代替确认。
- **提交门槛**：`.\gradlew.bat build` 必须 `BUILD SUCCESSFUL` 且单测全绿；`git status` 干净；未验证的部分写进 PR 正文，不能默默算完成。
- **不擅自扩大范围**：只改当前任务需要的文件；发现无关问题先报告，不顺手重构、不删除看起来「没用」的代码或文档。
- **启动游戏前先说明**：运行 `runClient` 前用一句话说明是否需要协助，以及 **≤15 字**的启动目的。

## 3. 事实来源

| 主题 | 唯一事实来源 |
| --- | --- |
| 行为、状态机、数值、验收用例 | [docs/SPEC.md](docs/SPEC.md) |
| 注册 ID、Java 接口、Mixin、资源契约、稳定度 | [docs/API.md](docs/API.md) |
| 硬约束全量清单、原因与历史踩坑 | [docs/PITFALLS.md](docs/PITFALLS.md) |
| 环境、镜像、两套游戏目录、冒烟复现、`gh` 与 CI 细节 | [docs/DEV-ENV.md](docs/DEV-ENV.md) |
| 包职责、依赖方向、状态所有权 | [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) |
| 原版依赖取舍 | [docs/COUPLING.md](docs/COUPLING.md) |
| 破坏性变更与迁移 | [docs/BREAKING.md](docs/BREAKING.md) |
| 玩家可见玩法、已知限制 | [README.md](README.md) |
| 文档索引与维护规则 | [docs/README.md](docs/README.md) |

## 4. 项目速览

- 新增生物「姚永寿」（`hush:yao_yongshou`）与刷怪蛋；基类 `PathAwareEntity`（**不继承羊驼**），普通寻路 + `RangedAttackMob` 吐口水；僵尸外形与原版贴图，刷怪蛋是单面平面模型。
- 产物 `build/libs/hush-0.1.0-SNAPSHOT.jar`；版本号字段是 `gradle.properties` 的 `version`，当前 `0.1.0-SNAPSHOT`，**未发布**。
- 四阶段按当前血量取档：<80% 进 Boss、<60% 完全锁定、≤30% 狂暴；击杀经验固定 500 点。
- 依赖版本：MC `1.21.1`、Loader `0.20.1`、Fabric API `0.116.17+1.21.1`；元数据区间 `>=1.21.1 <1.21.2`，装到未验证版本会在加载期被拒。
- 许可：保留全部权利（All Rights Reserved），正式发布前不授予使用许可。

## 5. 常用命令

```powershell
cd D:\pcl\FirstMob
$env:JAVA_HOME='D:\pcl\jdk-21'
$env:GRADLE_USER_HOME='D:\pcl\gradle_cache'

.\gradlew.bat build      # 编译 + 单测 + 资源校验；产物 build/libs/hush-0.1.0-SNAPSHOT.jar
.\gradlew.bat test       # 纯逻辑单测 49 条 / 7 个类，不需要进游戏
.\gradlew.bat runClient  # 开发客户端，日志 run/logs/latest.log
```

- 服务端冒烟（Carpet 1.4.147、`level-type=minecraft:flat`、`HUSH_DEBUG=1`、`HUSH_SMOKE_DONE` 后跑 `ci/fake_player_smoke.py`）的完整步骤见 [DEV-ENV §5](docs/DEV-ENV.md#5-本地复现服务端冒烟)。
- 手工验证 jar：把产物复制进 PCL 实例 `D:\pcl\.minecraft\versions\1.21.1-Fabric 0.20.1_mod\mods\` 再启动该实例；它与 `run/` 是两套目录，不要混用。

## 6. 代码结构

| 目录 / 文件 | 职责 |
| --- | --- |
| `src/main/java/com/example/hush/Hush.java` | 入口：注册实体/物品/音效，加入创造页签 |
| `entity/` | 实体编排、口水实体、穿甲伤害源、`TeleportSearch`、`goal/` 下 6 个 AI 目标 |
| `combat/` | 纯数值与几何：`CombatProfile`、`AttackBand`、`SonicCycle`、`GazeWatch` |
| `hearing/` | `AngerLedger`：愤怒、挑衅者资格、配对窗口、衰减 |
| `visual/` | Boss 血条 `BossBarView`、粒子 `EntityParticles` |
| `spawn/` | `ClassroomPolicy`（概率状态机）、`ClassroomStructure`（模板与池元素） |
| `mixin/` | `PlayerSoundMixin`、`LivingEntityArmorMixin`、`VillageClassroomMixin` |
| `registry/` | `ModEntities`、`ModItems`、`ModSounds` |
| `src/test/java/com/example/hush/` | 纯逻辑 JUnit，49 条（分布见 §7 末） |
| `src/client/java/com/example/hush/client/` | 客户端入口、模型、渲染器 |

依赖方向：`client → registry → entity → combat / hearing / visual / mixin`，底层包不得反向引用实体。实体类只做「编排 + 状态持有」，规则放进可单测的纯逻辑类；逐文件职责见 [ARCHITECTURE §2](docs/ARCHITECTURE.md#2-包结构)。

## 7. 硬约束速查

10–15 条最高频红线；每条的原因、边界与验收编号见 [PITFALLS](docs/PITFALLS.md)。

1. `targetSelector` 始终为空；反击只由 `damage()` 计数，不加回 `RevengeGoal` / `SpitRevengeGoal`，不改回继承 `LlamaEntity`。（[§1](docs/PITFALLS.md#1-目标与索敌)）
2. 同类永不被 `setTarget` 接受，口水永不伤害同类；目标已死亡时 `setTarget` 只允许清空。
3. 阶段 2+ 只在挑衅者中索敌（`resolveBossTarget` 只认 `ledger.isProvoker`），不得回退 `nearestPlayer()`；阶段 2 超 32 格脱锁，阶段 3/4 永不因距离脱锁。
4. 所有阶段 ≤5 格不生成口水；阶段 1 为「警觉吐口水、100 激怒只在 17~24 格放声波」；阶段 4 的 >16~24 格随机档是 75% 口水 8 点 / 25% 声波 12 点。（[§2](docs/PITFALLS.md#2-攻击档位伤害与穿甲)）
5. 口水与近战伤害类型必须 `"scaling": "never"`（否则和平难度清零），声波用 `minecraft:sonic_boom`。
6. 部分穿甲只能用 `YaoArmorPiercingDamageSource` + `LivingEntityArmorMixin`，**不要**拆成两次 `damage()`（同一 tick 会被无敌帧吞掉）。
7. 阶段属性重算比较 `getBaseValue()`；近战读最终 `GENERIC_ATTACK_DAMAGE`（力量 I 后 11 / 13），不要用 `CombatProfile.meleeDamage()`。（[§3](docs/PITFALLS.md#3-阶段属性与增益)）
8. 关键计时不许改：600 tick 无目标才退出 Boss（有离线/旁观挑衅者则暂停）、阶段 4 增益冷却 1200 tick、脱战回血 200 tick。
9. 挑衅者资格离线/旁观保留、`clearHearing()` 不清 `provokers`、只随死亡（`AFTER_DEATH`）或关服清空；愤怒与资格不写 NBT。（[§4](docs/PITFALLS.md#4-听觉愤怒与挑衅者)）
10. 注视遮挡每 5 tick 用 `RaycastContext.ShapeType.COLLIDER` 采样；冒烟世界必须 `level-type=minecraft:flat`。（[§5](docs/PITFALLS.md#5-注视跟随与传送)）
11. 教室每村只掷一次 80%（`CHANCE_PERCENT=80` / `ROLL_BOUND=100`），确认进入 `children` 后才 `markBuilt`，每村最多一间。（[§7](docs/PITFALLS.md#7-村庄教室生成)）
12. 版本区间保持 `>=1.21.1 <1.21.2`，Mixin `required: true`、描述符用字符串；升级前先看 [COUPLING](docs/COUPLING.md)。（[§6](docs/PITFALLS.md#6-表现资源与版本元数据)）
13. 代码规范：Tab 缩进；阈值/时长先定义类顶部常量；日志走 `debug(...)`（`HUSH_DEBUG=1` 或 `-Phush.debug=true`），不用 `LOGGER.info`；Mixin 回调用 `hush$` 前缀；资源 ID 一律 `Hush.id(...)`。

单测分布（共 49）：`CombatProfile` 10、`AngerLedger` 16、`AttackBand` 6、`ClassroomPolicy` 6、`GazeWatch` 5、`SonicCycle` 5、`TeleportSearch` 1。

## 8. 验证流程

1. `.\gradlew.bat build`：`BUILD SUCCESSFUL`，单测 49 条全绿（CI 跑同一条命令）。
2. `.\gradlew.bat runClient`：进世界不报 `InvalidMixinException`；测试世界先 `/kill @e[type=hush:yao_yongshou]`，再 `/summon hush:yao_yongshou ~ ~ ~`。
3. 最小回归集（按 [SPEC §10](docs/SPEC.md#10-验收用例)）：阶段 1 听觉与档位、24/32 格脱锁与阶段 3/4 不脱锁、各阶段伤害与穿甲、阶段 4 随机档与增益冷却、回血降档、600 tick 退回、刷怪蛋、同类免伤、和平难度、创造模式近战；改教室时加 [§10.1](docs/SPEC.md#101-村庄教室验收)。
4. 服务端冒烟：按 [DEV-ENV §5](docs/DEV-ENV.md#5-本地复现服务端冒烟) 跑 23 项断言（CI 门槛 ≥19）。
5. **无法自动验证**（必须在 PR 里说明）：具体伤害/穿甲数值（受血量上限、抗性、击退影响）、真实近战 11 点、血条/音效/粒子、原版贴图与音效事件是否改名、离线重连与真实断线。原版资源改名表现为粉黑格或无声，CI 查不出。

## 9. Git/PR 约定

- 仓库 `hwjsldgj/MC_FirstMob`（public）；`main` 受 ruleset 保护：必须走 PR、`build` 检查为绿才能合、禁止强推/删除 `main`、合并后自动删源分支。
- 大改动一律开分支，前缀与提交前缀一致：

  ```powershell
  git switch -c fix/xxx
  git add -A; git commit -m "fix: ..."
  git push -u origin fix/xxx
  gh pr create --base main
  gh pr merge --merge --delete-branch
  ```

- 提交信息用中文，前缀 `feat:` / `fix:` / `chore:` / `docs:` / `ci:`；一次提交只做一件事，文档单独用 `docs:`。
- PR 正文必填：**改了什么、怎么验证的、没验证什么**；用户可见变化附上手测步骤。
- `gh` 不在 PATH、`APPDATA` 缺失等环境问题与 CI job 细节见 [DEV-ENV §6–7](docs/DEV-ENV.md#6-github-cli-环境)。

## 10. 文档维护

| 改动 | 必须同步 |
| --- | --- |
| 行为、状态机、阈值、数值 | 先改 [SPEC](docs/SPEC.md)，再改代码，最后补 `CHANGELOG.md`（改 `setTarget` / `damage` / `shootAt` / `tryAttack` 尤其如此） |
| 注册 ID、资源键、Java 接口、Mixin 注入点 | [API](docs/API.md) + `CHANGELOG.md` |
| 包结构、职责划分、状态所有权 | [ARCHITECTURE](docs/ARCHITECTURE.md) + 本文件 §6 |
| 新增/解除原版依赖 | [COUPLING](docs/COUPLING.md)；真正解除时再登记 [BREAKING](docs/BREAKING.md) |
| 破坏性变更（存档、指令、数据包、二次开发） | [BREAKING](docs/BREAKING.md) + `CHANGELOG.md` |
| 用户可见玩法、已知限制 | [README](README.md) |
| 新增或推翻一条硬约束 | [PITFALLS](docs/PITFALLS.md)，并在 §7 补一条速查 |
| 环境、命令、镜像、CI | [DEV-ENV](docs/DEV-ENV.md) |

- 数值写常量名与当前值（如 `SONIC_RANGE`），避免「文档 40、代码 32」的漂移；正文用简体中文，ID、类名、方法签名、JSON 字段保持英文原文。
- 任何变更都补 `CHANGELOG.md` 的「未发布」，分类放「新增 / 修复 / 调整 / 工程 / 文档」。
