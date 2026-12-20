# 工程约定（AGENTS.md）

「肃静」（`hush`）是 Minecraft **1.21.1 Fabric** 模组，代码根 `D:\pcl\FirstMob`。

## 1. 协作铁律

- **输出简练**：先给结论和「改了哪里、怎么验证的」，不复述过程。
- **不清楚就停下来问**：需求、数值、触发条件、边界值、验收口径有歧义时立即提问；不猜、不自行补全、不用「合理默认」代替确认。
- **不擅自扩大范围**：只改本次任务需要的文件；无关问题先报告，不顺手重构。
- **启动游戏前说明**：跑 `runClient` 前一句话说明是否需要协助，目的 **≤15 字**。

提交前四项自检（缺一项不提交）：`build` 过且单测未减少（当前 74）· `git status` 只含本次文件 · 已补 `changelog.d/` 片段（不读也不改 `CHANGELOG.md`）· PR 正文写了「没验证什么」。

## 2. 事实来源

- **动手前必读**：行为、数值、验收 → [SPEC](docs/SPEC.md)；红线、原因、踩坑 → [PITFALLS](docs/PITFALLS.md)；环境、命令、镜像、CI → [DEV-ENV](docs/DEV-ENV.md)。
- **按需**：ID 与接口 → [API](docs/API.md)；包职责与依赖 → [ARCHITECTURE](docs/ARCHITECTURE.md)；原版依赖 → [COUPLING](docs/COUPLING.md)；破坏性变更 → [BREAKING](docs/BREAKING.md)；玩家玩法与已知限制 → [README](README.md)；改什么同步哪几份 → [docs/README §维护规则](docs/README.md#维护规则)。

## 3. 项目速览

- 生物「姚永寿」（`hush:yao_yongshou`）+ 刷怪蛋；基类 `PathAwareEntity`（**不继承羊驼**）、普通寻路 + `RangedAttackMob` 吐口水；僵尸外形，刷怪蛋是单面平面模型。产物 `build/libs/hush-0.1.0-SNAPSHOT.jar`，版本取 `gradle.properties` 的 `version`（未发布）。
- 四阶段按**当前血量**取档（80/60/30 三条线）；档位、护甲、增益与计时见 [SPEC §6 数值总表](docs/SPEC.md#6-数值总表)；击杀固定 500 点经验。
- 依赖 MC `1.21.1` / Loader `0.20.1` / Fabric API `0.116.17+1.21.1`；元数据 `>=1.21.1 <1.21.2`，未验证版本在加载期被拒。许可：保留全部权利。

## 4. 常用命令

```powershell
cd D:\pcl\FirstMob
$env:JAVA_HOME='D:\pcl\jdk-21'
$env:GRADLE_USER_HOME='D:\pcl\gradle_cache'

.\gradlew.bat build                                    # 编译 + 单测 + 资源校验
.\gradlew.bat test                                     # 纯逻辑单测 74 条，不进游戏
.\gradlew.bat test --tests "com.example.hush.combat.*" # 只跑某个包
.\gradlew.bat clean build                              # 结果可疑时先 clean
.\gradlew.bat runClient                                # 日志 run/logs/latest.log
```

- 首次构建下载依赖需要数分钟；出现 `Downloading` 时不要中断。
- 冒烟与 CI 复现见 [DEV-ENV §5](docs/DEV-ENV.md#5-本地复现服务端冒烟)，单测分布见 [DEV-ENV §4](docs/DEV-ENV.md#4-常用命令)。
- 手工验 jar：复制到 `D:\pcl\.minecraft\versions\1.21.1-Fabric 0.20.1_mod\mods\`，与 `run/` 是两套目录，不要混用。
- 记录改动：`python ci\changelog.py new docs "改了什么"` 写一个 `changelog.d/` 片段；`python ci\changelog.py notes` 预览。发版见 [DEV-ENV §10](docs/DEV-ENV.md#10-发版与发布说明)。

## 5. 代码结构

| 路径 | 职责 |
| --- | --- |
| `entity/` | 实体编排、口水实体、穿甲伤害源、`TeleportSearch`、`goal/` 下 6 个 AI 目标 |
| `combat/` | 纯数值、几何与状态机：`CombatProfile`、`AttackBand`、`SonicCycle`、`GazeWatch`、`SonicBarrage`、`DashState`、`ClearArea`、`ClearCooldown` |
| `hearing/` | `AngerLedger`：愤怒、挑衅者资格、配对窗口、衰减 |
| `visual/` · `spawn/` | Boss 血条与粒子 · `ClassroomPolicy`、`ClassroomStructure` |
| `mixin/` · `registry/` | 三个 Mixin · `ModEntities`、`ModItems`、`ModSounds` |
| `src/test/…` · `src/client/…` | 纯逻辑 JUnit · 客户端入口、模型、渲染器 |

依赖方向 `client → registry → entity → combat / hearing / visual / mixin`，底层不得反向引用实体；实体只做「编排 + 状态持有」，规则放进可单测的纯逻辑类。逐文件职责见 [ARCHITECTURE §2](docs/ARCHITECTURE.md#2-包结构)。

## 6. 硬约束速查

1. `targetSelector` 始终为空，反击只由 `damage()` 计数；不加回 `RevengeGoal`/`SpitRevengeGoal`，不继承 `LlamaEntity`。（P1-01）
2. 同类永不被 `setTarget` 接受，口水不伤同类；目标已死时 `setTarget` 只许清空。（P1-02、P1-07）
3. 阶段 2+ 只从挑衅者中索敌，不得回退 `nearestPlayer()`；阶段 2 超 32 格脱锁，阶段 3/4 永不因距离脱锁。（P1-05）
4. 未处于无伤声波状态时，≤5 格不生成口水；阶段 1 的远程手段由愤怒档位决定、声波只在激怒档；阶段 4 近距随机档按 `RANDOM_*` 常量取值。无伤声波状态（全部阶段、站定只放声波）优先于普通距离档。（P2-01～03、P8-02）
5. 口水与近战伤害类型必须 `"scaling": "never"`，声波用 `minecraft:sonic_boom`。（P2-04）
6. 部分穿甲只用 `YaoArmorPiercingDamageSource` + `LivingEntityArmorMixin`，**不得**拆成两次 `damage()`。（P2-05）
7. 阶段属性重算比 `getBaseValue()`；近战读最终 `GENERIC_ATTACK_DAMAGE`，不用 `CombatProfile.meleeDamage()`。（P3-03、P3-04）
8. 600 tick 无目标才退出 Boss（有待返回挑衅者则暂停）、阶段 4 增益冷却 1200 tick、脱战回血 200 tick，三者不许改。（P3-06～08）
9. 挑衅者资格离线/旁观保留，`clearHearing()` **不得**清 `provokers`；只随死亡或关服清空，不写 NBT。（P4-06、P4-09）
10. 注视遮挡每 5 tick 用 `RaycastContext.ShapeType.COLLIDER` 采样；冒烟世界必须 `level-type=minecraft:flat`。（P5-01、P5-02）
11. 教室每村只掷一次概率，确认进入 `children` 后才 `markBuilt`，每村最多一间。（P7-01、P7-02）
12. 版本区间 `>=1.21.1 <1.21.2`，Mixin `required: true`、描述符用字符串；升级前先看 [COUPLING](docs/COUPLING.md)。（P6-06）
13. 代码规范：Tab 缩进；阈值/时长先定在类顶部常量；日志走 `debug(...)`（`HUSH_DEBUG=1` 或 `-Phush.debug=true`），不用 `LOGGER.info`；Mixin 回调用 `hush$` 前缀；资源 ID 一律 `Hush.id(...)`。无 linter/格式化任务，手工保证。
14. 无伤声波：全部阶段、按当前目标计 60 秒无实际伤害（`SonicBarrage.NO_DAMAGE_TICKS = 1200`）即触发；只认 `damage()` 返回 true 的近战/口水/声波/冲刺接触实际伤害来重置与计数，创造/免疫不算；只放现有声波并站定、实际命中 2 次退出，目标失效即清零；冲刺期间暂停计时且不得进入，状态不写 NBT。（P8-01、P8-02）
15. 入场清场：进入 Boss 清 5³（中心 S 上方第 3 格）、进入阶段 4 清 7³（中心 S 上方第 4 格），阶段 1 愤怒不清；两种各有独立 900 tick 冷却、只在对应清场触发时重置，低血量直接进 Boss 两者同瞬间各判各的；只清可破坏非流体方块且不掉落，不可破坏方块/流体保留、实体与支撑块不动。（P8-03～P8-05）
16. 冲刺：仅在主动追击的当前玩家目标上、连续 200 tick 窗口位移 <0.1 格时触发，固定 0.6 格/tick 追踪、最长 600 tick，碰到目标或目标失效即结束；期间速度 V（amp 4）+抗性 IV（amp 3）直到结束并恢复常规增益，禁用一切攻击（Goal 与攻击入口双层拒绝）。接触扫掠碰撞箱内所有存活非旁观玩家，`hush:yao_dash` 单次 18 点（10 穿甲，`scaling: never`），不设冲刺专属冷却、靠原版无敌帧；受击本身不打断，状态不写 NBT。（P8-06～P8-09）
17. 冲刺清障只在正常 `move` 被挡时清“碰撞形状与前进扫掠盒相交”的可破坏非流体方块、不掉落；不得挖脚下/支撑地面、可走的台阶/坡面或清不可破坏方块与流体，不得穿墙，被挡满 30 秒结束。（P8-10）

## 7. 验证流程

1. `.\gradlew.bat build`：`BUILD SUCCESSFUL`，74 条单测全绿（CI 跑同一条）。
2. `.\gradlew.bat runClient`：进世界不抛 `InvalidMixinException`；测试前先 `/kill @e[type=hush:yao_yongshou]` 再 `/summon hush:yao_yongshou ~ ~ ~`。
3. 手工回归：按 [SPEC §10](docs/SPEC.md#10-验收用例) 逐项做，改到哪条验哪条；改教室加 [§10.1](docs/SPEC.md#101-村庄教室验收)。
4. 服务端冒烟：按 [DEV-ENV §5](docs/DEV-ENV.md#5-本地复现服务端冒烟) 跑 23 项断言（CI 门槛 ≥19）。
5. **自动化验证不到**（PR 里必须写明）：具体伤害/穿甲数值、真实近战 11 点、血条/音效/粒子、原版贴图与音效是否改名、离线重连与真实断线。

`BUILD FAILED`、`InvalidMixinException`、CI 变红：先看 [DEV-ENV §9 常见失败与排查](docs/DEV-ENV.md#9-常见失败与排查)。

## 8. Git/PR 约定

- 仓库 `hwjsldgj/MC_FirstMob`；`main` 受 ruleset 保护：必须走 PR、`build` 绿才能合、禁止强推与删除、合并后自动删源分支。
- 大改动一律开分支，提交前缀用 `feat:` / `fix:` / `chore:` / `docs:` / `ci:`；一次提交只做一件事，文档单独用 `docs:`。

  ```powershell
  git switch -c fix/xxx
  git add -A; git commit -m "fix: ..."; git push -u origin fix/xxx
  gh pr create --base main; gh pr merge --merge --delete-branch
  ```

- PR 正文必填三项：**改了什么、怎么验证的、没验证什么**；`gh` 不在 PATH、`APPDATA` 缺失见 [DEV-ENV §6](docs/DEV-ENV.md#6-github-cli-环境)，CI job 细节见 [§7](docs/DEV-ENV.md#7-ci-工作流)。
- 周更 tag 自动打：每周一 08:00（Asia/Shanghai）`weekly-tag` 给 `main` 打 `v<version>-<yyyymmdd>`；该 commit 的 `build` 未绿、自上个 tag 起只有文档改动（`*.md` / `docs/` / `changelog.d/`）、或 HEAD 已标记时跳过。只打 tag，不发 Release。可用 `workflow_dispatch` 的 `dry_run` 预演。

## 9. 文档维护

- 改行为：先改 [SPEC](docs/SPEC.md)，再改代码，最后补 `changelog.d/` 片段；改 ID/资源键同步 [API](docs/API.md)，改用户可见功能同步 [README](README.md)。
- `CHANGELOG.md` 是生成物：平时不读、不手改；发版用 `python ci\changelog.py release --version X --write` 合并片段，再用 `notes --out` 生成同一份说明写到 tag 与 Release。
- 新增或推翻硬约束：先写进 [PITFALLS](docs/PITFALLS.md) 并编号，再在 §6 补一行；映射表见 [docs/README §维护规则](docs/README.md#维护规则)。
