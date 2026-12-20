# 工程约定（AGENTS.md）

`D:\pcl\FirstMob`（Minecraft **1.21.1 Fabric** 模组「肃静」，mod id `hush`）的工程入口。**改代码前先读完本页**：这里只留高频约定、命令与硬约束；环境细节、踩坑原因与验收步骤在文末「事实来源」表指向的文档中，需要时再展开。

## 1. 协作铁律

- **输出简练**：先给结论和「改了哪里、怎么验证的」，不复述过程、不堆背景；细节等被问再展开。
- **不清楚就停下来问**：需求、数值、触发条件、边界值、验收口径有任何歧义时**立即提问**；不要猜测，不要自行补全，也不要用「合理默认」代替确认。
- **启动游戏前先说明**：运行 `runClient` 前用一句话说明是否需要协助，以及 **≤15 字**的启动目的。
- **验证后再提交**：一轮改动实现并通过 `build` 后立即提交；没验证的部分在 PR 正文写清。
- **不擅自扩大范围**：只改当前任务需要的文件；发现无关问题先报告，不顺手重构。

## 2. 事实来源

| 主题 | 唯一事实来源 |
| --- | --- |
| 行为、状态机、数值、验收用例 | [docs/SPEC.md](docs/SPEC.md) |
| 注册 ID、Java 接口、Mixin、资源契约、稳定度 | [docs/API.md](docs/API.md) |
| **硬约束全量清单与踩坑原因** | [docs/PITFALLS.md](docs/PITFALLS.md) |
| 环境、镜像、两套游戏目录、冒烟复现、`gh` 与 CI 细节 | [docs/DEV-ENV.md](docs/DEV-ENV.md) |
| 包职责、依赖方向、状态所有权、拆分状态 | [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) |
| 原版依赖逐项取舍 | [docs/COUPLING.md](docs/COUPLING.md) |
| 破坏性变更与迁移 | [docs/BREAKING.md](docs/BREAKING.md) |
| 玩家可见玩法、已知限制 | [README.md](README.md) |
| 文档索引与维护规则 | [docs/README.md](docs/README.md) |

## 3. 项目速览

- 新增生物「姚永寿」（`hush:yao_yongshou`）与刷怪蛋；基类 `PathAwareEntity`（不继承羊驼），普通寻路 + `RangedAttackMob` 吐口水；僵尸外形 + 原版贴图，刷怪蛋是自定义贴图的平面模型（单面、正反共面）。
- 四阶段按当前血量取档：<80% 进 Boss、<60% 完全锁定、≤30% 狂暴。
- 版本号在 `gradle.properties` 的 `version`（当前 `0.1.0-SNAPSHOT`，**未发布**）；产物 `build/libs/hush-0.1.0-SNAPSHOT.jar`。
- 许可：保留全部权利（All Rights Reserved），正式发布前不授予使用许可。

## 4. 常用命令

```powershell
cd D:\pcl\FirstMob
$env:JAVA_HOME='D:\pcl\jdk-21'
$env:GRADLE_USER_HOME='D:\pcl\gradle_cache'

.\gradlew.bat build      # 编译 + 单测 + 资源校验；产物 build/libs/hush-0.1.0-SNAPSHOT.jar
.\gradlew.bat test       # 纯逻辑单测 49 条 / 7 个类，不需要进游戏
.\gradlew.bat runClient  # 开发客户端，日志 run/logs/latest.log
```

- 服务端假玩家冒烟（Carpet 1.4.147、`level-type=minecraft:flat`、`HUSH_DEBUG=1`、看到 `HUSH_SMOKE_DONE` 后跑 `ci/fake_player_smoke.py`）的完整步骤见 [DEV-ENV §5](docs/DEV-ENV.md#5-本地复现服务端冒烟)。
- 手工验证 jar：把产物复制进 PCL 实例 `D:\pcl\.minecraft\versions\1.21.1-Fabric 0.20.1_mod\mods\`，用 PCL 启动该实例；与 `run/` 是两套目录，不要混用。

## 5. 代码结构与测试

```
src/main/java/com/example/hush      Hush 入口；entity（含 goal/）/ hearing / combat / visual / spawn / mixin / registry
src/test/java/com/example/hush      combat / hearing / spawn / entity 四组 JUnit，共 49 条
src/client/java/com/example/hush/client   HushClient、YaoYongshouModel、YaoYongshouRenderer
```

- 单测分布：`CombatProfile` 10、`AngerLedger` 16、`AttackBand` 6、`ClassroomPolicy` 6、`GazeWatch` 5、`SonicCycle` 5、`TeleportSearch` 1。
- 实体类只做编排，可独立测试的规则放纯逻辑类；依赖方向 `client → registry → entity → combat / hearing / visual / mixin`。逐文件职责、状态所有权与拆分历史见 [ARCHITECTURE](docs/ARCHITECTURE.md#2-包结构)。

## 6. 硬约束速查

以下改动前必须确认；每条的原因、边界与验收编号见 [PITFALLS](docs/PITFALLS.md)。

- `targetSelector` 始终为空；反击只由 `damage()` 计数，不加回 `RevengeGoal` / `SpitRevengeGoal`，不改回继承 `LlamaEntity`。
- 同类永不被 `setTarget` 接受，口水永不伤害同类；目标已死亡时 `setTarget` 只允许清空。
- 阶段 2+ 只在挑衅者中索敌（`resolveBossTarget` 只认 `ledger.isProvoker`），不得回退 `nearestPlayer()`；阶段 2 超 32 格脱锁，阶段 3/4 永不因距离脱锁。
- 所有阶段 ≤5 格不生成口水；阶段 1 档位为「警觉吐口水、100 激怒只在 17~24 格放声波」；阶段 4 的 >16~24 格随机档为 75% 口水 8 点、25% 声波 12 点。
- 口水/近战伤害类型必须 `"scaling": "never"`（和平难度不清零）；声波用 `minecraft:sonic_boom`。
- 部分穿甲只能用 `YaoArmorPiercingDamageSource` + `LivingEntityArmorMixin`，**不要**拆成两次 `damage()`（无敌帧吞伤害）。
- 阶段属性重算比较 `getBaseValue()`；近战读最终 `GENERIC_ATTACK_DAMAGE`（力量 I 后 11 / 13），不要用 `CombatProfile.meleeDamage()`。
- 关键计时：600 tick 无目标才退出 Boss（有离线/旁观挑衅者则暂停）、阶段 4 增益冷却 1200 tick、脱战回血 200 tick。
- 挑衅者资格离线/旁观保留、`clearHearing()` 不清 `provokers`、只随死亡（`AFTER_DEATH`）或关服清空；愤怒与资格不写 NBT。
- 注视遮挡每 5 tick 用 `RaycastContext.ShapeType.COLLIDER` 采样；冒烟世界必须超平坦。
- 教室每村只掷一次 80%（`CHANCE_PERCENT=80` / `ROLL_BOUND=100`），确认进入 `children` 后才封顶，每村最多一间。
- `fabric.mod.json` 版本区间 `>=1.21.1 <1.21.2`，Mixin `required: true`、描述符用字符串；升级前先看 [COUPLING](docs/COUPLING.md)。
- 代码规范：Tab 缩进；阈值/时长先定义类顶部常量；日志走 `debug(...)`（`HUSH_DEBUG=1` 或 `-Phush.debug=true`），不用 `LOGGER.info`；Mixin 回调 `hush$` 前缀；资源 ID 一律 `Hush.id(...)`。

## 7. 验证流程

1. `.\gradlew.bat build`：必须 `BUILD SUCCESSFUL`、单测全绿（CI 跑同一条命令）。
2. `.\gradlew.bat runClient`：Mixin 注入失败会在启动或进世界时报 `InvalidMixinException`。
3. 测试世界常残留多只姚永寿（日志多个 `[Yao#id]`），先清场：

   ```mcfunction
   /kill @e[type=hush:yao_yongshou]
   /summon hush:yao_yongshou ~ ~ ~
   /give @s hush:yao_yongshou_spawn_egg
   ```

4. 按 [SPEC §10 验收用例](docs/SPEC.md#10-验收用例) 逐条回归，至少覆盖：阶段 1 听觉、24/32 格脱锁、阶段 3/4 永不脱锁、各阶段伤害与穿甲、阶段 4 随机档与增益冷却、回血降档、600 tick 退回、刷怪蛋、同类、和平难度、创造模式近战；教室见 [§10.1](docs/SPEC.md#101-村庄教室验收)。
5. 服务端冒烟按 [DEV-ENV §5](docs/DEV-ENV.md#5-本地复现服务端冒烟) 跑：23 项断言（CI 门槛 ≥19），只证明口水能命中掉血，具体伤害/穿甲仍要手工验。

## 8. Git、PR 与提交

- 仓库 `hwjsldgj/MC_FirstMob`（public），`main` 受 ruleset 保护：必须走 PR、`build` 检查为绿才能合、禁止强推与删除 `main`、合并后自动删源分支。
- 大改动一律开分支，前缀同提交前缀：

  ```powershell
  git switch -c fix/xxx
  git add -A; git commit -m "fix: ..."
  git push -u origin fix/xxx
  gh pr create --base main      # 标题与正文用中文
  gh pr merge --merge --delete-branch
  ```

- 提交信息用中文，前缀 `feat:` / `fix:` / `chore:` / `docs:` / `ci:`；一次提交只做一件事，文档单独用 `docs:`，提交前 `git status` 干净且 `build` 通过。
- PR 正文至少写：改了什么、怎么验证的、没验证什么。CI 细节、`gh` 路径与规则集历史见 [DEV-ENV §6–7](docs/DEV-ENV.md#6-github-cli-环境)。

## 9. 文档维护

- 单一事实来源：行为/数值 → SPEC；接口/ID/资源键 → API；约束与踩坑 → PITFALLS；环境与命令 → DEV-ENV；玩家可见 → README；本文件只做索引与速查。
- 同改同测：改行为先改 SPEC，再改代码，最后补 `CHANGELOG.md`；改 ID/资源键同步 API 与 CHANGELOG；改用户可见功能同步 README。改 `setTarget` / `damage` / `shootAt` / `tryAttack` 时尤其要先改 SPEC。
- 正文用简体中文；ID、类名、方法签名、JSON 字段保持英文原文；数值写常量名与当前值，避免漂移。完整维护规则见 [docs/README.md](docs/README.md)。

## 10. 已知限制

见 [README 的「已知限制」](README.md#已知限制)与 [SPEC §11](docs/SPEC.md#11-已知限制)：自动化只到服务端，具体伤害/穿甲数值、血条、音效、粒子仍需手工或客户端验收；原版资源改名会表现为粉黑格或无声，CI 查不出来。
