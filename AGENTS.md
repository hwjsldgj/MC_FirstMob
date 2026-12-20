# 工程约定（AGENTS.md）

`D:\pcl\FirstMob` 的工程入口：环境、命令、结构、红线与踩坑、验证、Git 流程。**改代码前先读这一页。**

本文件只写工程约定，不复述行为细节与数值。各主题的唯一事实来源：

| 主题 | 事实来源 |
| --- | --- |
| 行为、状态机、数值、验收用例 | [docs/SPEC.md](docs/SPEC.md) |
| 注册 ID、Java 接口、Mixin、资源契约、稳定度 | [docs/API.md](docs/API.md) |
| 原版依赖逐项取舍 | [docs/COUPLING.md](docs/COUPLING.md) |
| 包职责、依赖方向、拆分状态 | [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) |
| 破坏性变更与迁移 | [docs/BREAKING.md](docs/BREAKING.md) |
| 玩家可见玩法、已知限制 | [README.md](README.md) |
| 文档索引与维护规则 | [docs/README.md](docs/README.md) |

> 工作区根 `D:\pcl` 的旧 `AGENTS.md` 已废弃，宿主环境相关内容已并入本文件。`D:\pcl` 是 PCL 启动器根目录、**不是** git 仓库，不要在那里 `git init`。

## 1. 项目速览

Minecraft **1.21.1 Fabric** 模组「肃静」（`hush`），新增生物「姚永寿」（`hush:yao_yongshou`）与刷怪蛋。

- 基类 `PathAwareEntity`（不继承羊驼），普通寻路 + `RangedAttackMob` 吐口水；僵尸外形 + 原版僵尸贴图，刷怪蛋是自定义贴图的平面模型（单面、正反共面）。
- 四阶段按当前血量取档：<80% 进 Boss、<60% 完全锁定、≤30% 狂暴。
- 版本号在 `gradle.properties` 的 `version`，当前 `0.1.0-SNAPSHOT`（**未发布**，不要写成正式版号）；产物 `build/libs/hush-0.1.0-SNAPSHOT.jar`。
- 许可：保留全部权利（All Rights Reserved），正式发布前不授予使用许可。

## 2. 环境

### 2.1 工具链与路径

| 项目 | 值 |
| --- | --- |
| 工作区根 / cwd | `D:\pcl` / `D:\pcl\FirstMob`；相对路径按 cwd 解析，操作 PCL 根目录的其他文件时写绝对路径 |
| JDK | `D:\pcl\jdk-21`（Microsoft OpenJDK 21.0.13.0.2 LTS），用 `JAVA_HOME` 指向它 |
| Gradle 缓存 | `D:\pcl\gradle_cache`（`GRADLE_USER_HOME`） |
| Gradle | 9.4.0（Loom 1.15.5 的 `-remap` 插件要求 9.x） |

- 仓库不写 `org.gradle.java.home`：本机路径写进仓库会让他人机器与 CI 直接构建失败，本地与 CI 都靠 `JAVA_HOME` 选 JDK 21。
- `run/`、`build/`、`.gradle/`、`*.log` 在 `.gitignore` 中；`run-client-test.log` 属本地日志，不要提交。

### 2.2 两个游戏目录（不要混用）

| 用途 | 路径 | 说明 |
| --- | --- | --- |
| 开发客户端 | `FirstMob/run/` | `gradlew.bat runClient` 的独立游戏目录；存档 `run/saves/新的世界`，日志 `run/logs/latest.log` |
| PCL 实例 | `D:\pcl\.minecraft\versions\1.21.1-Fabric 0.20.1_mod\` | 手工验证正式 jar 用；版本隔离，`mods/` 目前只有 `fabric-api-0.116.17+1.21.1.jar` |

手工验证 jar：把 `build/libs/hush-0.1.0-SNAPSHOT.jar` 复制进**该实例**的 `mods/`，再用 PCL 启动这个实例。两套目录互不影响，不要把一边的存档或配置当成另一边。

PCL 根目录的其余内容（`jdk-21/`、`gradle_cache/`、`.minecraft/`、`PCL/` 配置与日志、启动器 exe、`整合包/`、`schematic-manager/`）与本项目无关或只读，未经明确要求不要修改。

### 2.3 网络与镜像

- Maven 走阿里云镜像，Gradle 发行包走腾讯云，Loom 的库与版本清单走 BMCLAPI（`loom_libraries_base` / `loom_version_manifests`）。
- `loom_resources_base` 单独走官方 `resources.download.minecraft.net`：BMCLAPI 的 assets 会卡在大体积语言文件（600~770 KB）上，`runClient` 停在 `:downloadAssets`；2026-11-21 实测官方 CDN 可直连并下完。CI runner 在海外，`LOOM_ARGS` 已整体改回官方源。
- 下载失败先看 `gradle_cache` 是否已有缓存；不要擅自换全局代理或改镜像地址。

### 2.4 权限与隐私

- 权限取决于会话开始时的快照（Full Access 下命令直接执行）；若被拒，按提示对**同一条命令**提升权限重试一次并在理由里说明，不要改 ACL 绕过。
- 只读检查优先，不要长期用全权限跑无关命令。
- 不要把 `.minecraft/launcher_profiles.json`、`PCL/config.v1.yml`、账号令牌或完整启动器日志贴进对话、提交或文档。

## 3. 常用命令

```powershell
cd D:\pcl\FirstMob
$env:JAVA_HOME='D:\pcl\jdk-21'
$env:GRADLE_USER_HOME='D:\pcl\gradle_cache'

.\gradlew.bat build      # 编译 + 单测 + 资源校验；产物 build/libs/hush-0.1.0-SNAPSHOT.jar
.\gradlew.bat test       # 只跑纯逻辑单测：49 条 / 7 个类，不需要进入游戏（分布见 §4）
.\gradlew.bat runClient  # 开发客户端，日志 run/logs/latest.log
git status --short
git log --oneline -5
```

### 3.1 本地复现服务端冒烟

```powershell
cd D:\pcl\FirstMob
# 1) 准备：python ci\fetch_carpet.py（固定版本 Carpet 1.4.147 放进 run/mods）
# 2) run/eula.txt 写 eula=true；run/server.properties 设
#    level-name=smoke、enable-rcon=true、rcon.port=25575、rcon.password=hush-smoke、
#    level-type=minecraft\:flat（冒烟世界必须超平坦，否则注视用例无法触发）
$env:HUSH_DEBUG='1'      # 打开 debug(...) 日志
.\gradlew.bat runServer
# 3) 看到 HUSH_SMOKE_DONE 后，在 ci 目录跑（脚本自己停服）：
cd ci
python fake_player_smoke.py --report ..\build\smoke-report.txt --log ..\run\logs\latest.log
# 只想手动发指令时：
python ci\rcon_cmd.py 127.0.0.1 25575 hush-smoke --file <命令文件>
```

冒烟数据包要先放进 `run/smoke/datapacks`（复制 `ci/smoke-datapack`），否则启动后不会打印 `HUSH_SMOKE_*` 标记。

## 4. 代码结构

```
src/main/java/com/example/hush
├── Hush.java                       # 入口：注册实体/物品/音效、加入创造页签
├── entity
│   ├── YaoYongshouEntity.java      # 普通寻路 + 吐口水 + 四阶段战斗 + 振动听觉 + 声波 + 反击（只做编排）
│   ├── YaoYongshouSpitEntity.java  # 口水：伤害 / 穿甲 / 击退 / 同类免伤（自有类型 hush:yao_spit）
│   ├── YaoArmorPiercingDamageSource.java  # 带穿甲值的伤害源
│   ├── TeleportSearch.java         # 传送落点搜索（3×3×4 空地 + 世界边界），有单测
│   └── goal                        # 6 个 AI 目标，各自一个文件
├── hearing
│   └── AngerLedger.java            # 愤怒 / 挑衅者资格 / 配对窗口 / 限频 / 衰减（纯逻辑，有单测）
├── visual
│   ├── BossBarView.java            # Boss 血条：追踪 / 节流 / 狂暴配色
│   └── EntityParticles.java        # 变身、狂怒、拖尾、扬尘粒子（只表现）
├── mixin
│   ├── PlayerSoundMixin.java       # 拦 PlayerEntity#playSound，只补未记录音效
│   ├── LivingEntityArmorMixin.java # 把穿甲值从护甲结算中拆出来
│   └── VillageClassroomMixin.java  # 普通平原村庄房屋池：每村 80%、最多一间教室
├── registry
│   ├── ModEntities.java            # 实体类型 + 属性
│   ├── ModItems.java               # 刷怪蛋
│   └── ModSounds.java              # 自定义音效事件（转发原版声音，换字幕）
├── spawn
│   ├── ClassroomPolicy.java        # 村庄级 80% 判定与「最多一间」状态机（纯逻辑，有单测）
│   └── ClassroomStructure.java     # 教室模板 ID、普通平原房屋池键、池元素单例
└── combat
    ├── CombatProfile.java          # 四阶段纯数值表（阈值/护甲/伤害/距离/节奏），有单测
    ├── AttackBand.java             # 距离 → 攻击档（顺序即优先级），有单测
    ├── SonicCycle.java             # 声波蓄力/间隔节拍（Boss 与阶段 1 各一个实例），有单测
    └── GazeWatch.java              # 「玩家是否注视目标」的角度/距离判定，有单测
src/test/java/com/example/hush
├── combat
│   ├── CombatProfileTest.java      # 阶段表、距离档与节奏常量的 JUnit 用例（10）
│   ├── GazeWatchTest.java          # 注视判定的角度/距离边界用例（5）
│   ├── SonicCycleTest.java         # 声波蓄力/间隔节拍（5）
│   └── AttackBandTest.java         # 距离 → 攻击档查表（6）
├── hearing
│   └── AngerLedgerTest.java        # 愤怒、挑衅者资格、配对窗口、限频、活跃衰减/离线冻结、死亡清除的 JUnit 用例（16）
├── spawn
│   └── ClassroomPolicyTest.java    # 80/100 概率边界、只掷一次、建成后不再提供（6）
└── entity
    └── TeleportSearchTest.java     # 传送落点的 3×3 边界足迹（1）
src/client/java/com/example/hush/client
├── HushClient.java                 # 客户端入口（只注册渲染器）
├── YaoYongshouModel.java           # 僵尸骨架 + 僵尸手臂动画
└── YaoYongshouRenderer.java        # 僵尸模型渲染器
docs/                               # SPEC / API / COUPLING / ARCHITECTURE / BREAKING / 文档索引
```

单测合计 49 条；新增或调整纯逻辑时同步更新上面的类名与条数（`gradlew.bat test` 给出真实总数）。实体类只做编排，具体规则放在可单测的纯逻辑类里，行数不写死。

## 5. 红线与踩坑（别改回去）

下面每条都是「约束 + 原因 + 踩过的坑」，按主题分组，逐条自检；行为口径以 [SPEC §9 不变量](docs/SPEC.md#9-不变量) 与各章为准。

### 5.1 目标与索敌

- `targetSelector` 始终为空；反击只由 `damage()` 计数，不靠 `RevengeGoal`。旧基类 `LlamaEntity` 的 `targetSelector` 自带 `SpitRevengeGoal`，会在清空目标后立刻锁回上次攻击者；现在基类是 `PathAwareEntity`，`initGoals` 仍先 `goalSelector.clear()` / `targetSelector.clear()` 再重建。不要改回继承羊驼，也不要加回 `RevengeGoal` / `SpitRevengeGoal`。
- 同类永不被 `setTarget` 接受，口水永不伤害同类。
- 未攻击过它、也没发出被它听到声音的玩家不得被索敌：阶段 1 只由愤怒/受击反击产生目标；阶段 2+ 的 `resolveBossTarget` 只能从 `ledger.isProvoker(uuid)` 的玩家中选，不得回退到任意 `nearestPlayer()`。
- `nearestPlayer()` 仍服务于空闲跟随与注视，不能直接改它的含义；Boss 索敌用 `nearestProvoker` / `getEligibleProvoker` / `isEligibleProvoker`。
- 阶段 2+ 只在挑衅者中索敌：阶段 2 超 32 格脱锁，阶段 3/4 永不因距离脱锁，无可用挑衅者时不立即索敌。
- 近战抢目标：`CloseMeleeGoal` 必须在 `canStart` 与 `shouldContinue` 两处都卡 5 格，否则会在 6~16 格区间抢走口水的目标。
- 目标已死亡/已移除时，`setTarget` 只允许清空，不允许换成别人。
- 反击计数只在 `shootAt` / `tryAttack` 真正命中时扣减。
- 没有幼年、繁殖、骑乘与箱子：`isBaby()` 恒 false，`interactMob` 返回 `PASS`；新基类没有羊驼的繁殖/幼年接口，不要覆写或加回来（刷怪蛋只用 `spawnEgg` 流程，不生成幼体）。

### 5.2 攻击档位、伤害与穿甲

- 阶段 1 的远程手段只由愤怒档位决定：警觉吐口水，100 激怒只在 17~24 格放声波；6~16 格仍吐口水。
- 近战距离内不生成口水（所有阶段 ≤5 格）；声波蓄力开始后必须先打完这一发，不能被新一轮决策打断。
- 阶段 4 的 >16~24 格随机档：75% 口水 8 点、25% 声波 12 点，均带击退。
- 和平难度不清零伤害：`PlayerEntity.damage` 会把 `isScaledWithDifficulty()` 的伤害清零，所以口水和近战都用自定义伤害类型（`yao_spit` / `yao_melee`），`"scaling": "never"`；声波继续用 `minecraft:sonic_boom`。
- 部分穿甲不能拆两次伤害：同一 tick 第二次 `damage()` 会走无敌帧被吞。用 `YaoArmorPiercingDamageSource` + `LivingEntityArmorMixin`，在 `applyArmorToDamage` 里先减穿甲值、`RETURN` 时再加回。
- 穿甲值按本次伤害封顶；负值或非有限值要有兜底，避免变成加血。
- 击退方向：`LivingEntity.takeKnockback(strength, x, z)` 内部会取反，要传「从目标指向攻击者」的向量。
- 致命伤后不再锁定或吐口水：`damage()` 在 `super.damage()` 之后检查 `isAlive()`，已死就只做清理。
- 首次锁定只在真正发射口水后写冷却；`shootAt` 要返回「是否发射」，不能按「尝试过」算。
- 击杀经验固定 **500 点**（`getXpToDrop` 返回 `BOSS_XP_REWARD`），非 Boss 形态也一样；要改先改 SPEC 与 README。

### 5.3 阶段、属性与增益

- 属性表自己补：`movement_speed` 0.175、`follow_range` 40、`step_height` 1、`safe_fall_distance` 6、`fall_damage_multiplier` 0.5；`MobEntity` 默认没有 `GENERIC_ATTACK_DAMAGE`，`ModEntities` 里必须补基值 5，近战才不会崩。
- 阶段护甲每 tick 按档重算：5 / 10 / 15 / 20，韧性 0；`GENERIC_ATTACK_DAMAGE` 基值 5 / 8 / 8 / 10。
- 力量 I 必须进近战：阶段 3/4 的 `tryAttack` 读最终 `GENERIC_ATTACK_DAMAGE`（含力量 I 的 +3，即 11 / 13），不能直接用 `CombatProfile.meleeDamage()`，否则面板显示 11/13、实际仍打 8/10。
- 阶段属性重算必须比较 `getBaseValue()`，不能比较被力量修饰的最终值，否则每 tick 都误判「需要重算」并把 `FORM` 日志刷爆。
- `ensureInfiniteEffect` 必须返回 `addStatusEffect` 的真实结果，不能假定一定成功（已有同效果时不会再添加）。
- 阶段 4 的额外增益由「跌破 30%」的事件触发，冷却 **1200 tick**，可重复触发；不要每 tick 无条件续。
- 回血跨阈值只降阶段、撤增益，不退出 Boss 形态；退出只在连续 **600 tick** 无目标、且没有可返回的挑衅者时发生；退回后血量仍 <80% 需重新获得目标才再变身（`bossFormDormant`）。
- 脱战回血：200 tick 未受伤且未满血时挂生命恢复 I，满血或挨打立即移除。

### 5.4 听觉、愤怒与挑衅者

- 单一愤怒入口：振动为主，音效只补「没有对应 GameEvent」的声音（2 tick 配对）。不要给同一事件既发振动又单独加愤怒，否则翻倍。
- 振动事件不在同一 tick 到达，且带距离延迟；补充音效要能回滚：同 tick 先按 `accepts` 标记，`undoSupplementIfAny` 在官方事件到达时撤销补充值。
- `Vibrations` 每 tick 要推进 `Vibrations.Ticker.tick`，并把 `updateEventHandler` 交给实体的 `EntityGameEventHandler`，否则振动永远收不到。
- 愤怒 0~100，每 20 tick 减 1：<30 冷静 / 30~99 警觉 / 100 激怒；声波在 100 进入、<90 退出，避免边界抖动。
- 好奇只属于阶段 1 的冷静无目标状态：看声源 40 tick、冷却 40 tick；有目标、放声波或进 Boss 立即停止。
- 挑衅者资格不随愤怒衰减：离线、旁观、退出 Boss（`clearHearing()`）都保留，只随玩家死亡（`AFTER_DEATH` → `forgetPlayerOnDeath`）或服务器关闭清空；`clearHearing()` 只清愤怒/听觉/限频记忆，**不得**清 `provokers`；愤怒与资格都不写 NBT。
- 离线/旁观期间愤怒衰减要冻结：`AngerLedger.decayIfDue(..., active)` 只对非旁观、在线的玩家生效，返回后继续。
- 离线/旁观只清实体级引用，不清账本：`forgetInvalidPlayers` 的账本谓词是 `player == null || player.isAlive()`；`dropInvalidTarget` 只清指向他们的当前目标、反击/攻击者、`sonicTarget`、阶段 3/4 `lockTarget`、Boss 声波节拍与寻路。返回后阶段 1 从冻结的愤怒继续，Boss 凭保留的挑衅者资格重新锁定。不要把离线/旁观玩家当成「应清除」传给 `retainPlayers`。
- 死亡必须即时清除：Fabric `ServerLivingEntityEvents.AFTER_DEATH` 调用所有已加载姚永寿的 `forgetPlayerOnDeath(uuid)`，清资格/愤怒/记忆/目标/硬锁，覆盖「死亡后立刻断开」；Carpet 假玩家的 `/kill` 不触发玩家 `onDeath`，可用来模拟纯离线；真实死亡用 `/damage ... minecraft:generic_kill`（日志 `HEARING forget`）。验收用 A17/A24/A33/A34/A38/A39。
- Boss 阶段存在离线/旁观挑衅者时，`hasPendingProvoker()` 让 `updateBossFormRevert` 暂停退回计时等待返回；Boss 听声只 `markProvoker`，不加愤怒/好奇，也不放声波。
- `YaoVibrationCallback.accepts` 不能因 `bossForm` 直接拒绝，`dispatchSupplement` 也不能跳过 Boss，否则「发出声音」的玩家永远进不了 Boss 的可锁定集合。验收用 A34–A36、A38、A39 与本地 R4/R5 回归。

### 5.5 注视、跟随与传送

- 注视遮挡按方块碰撞箱：每 **5 tick** 用 `RaycastContext.ShapeType.COLLIDER` 采样，隔墙不算，但玻璃、树叶这类有碰撞箱的方块也会挡住；不要改成只看距离与夹角，也不要改成每 tick 采样。
- 注视验收依赖超平坦世界（`level-type=minecraft:flat`），否则射线被地形挡住、`GAZE` 分支不触发。
- 空闲传送：偏角 35°~145°（左右随机，**不要出现正前方**），半径 18~22，落点需 3×3×4 空地；找不到就退到 48~64 格再试，5 秒（100 tick）后重试。
- 3×3 足迹必须完整落在 `WorldBorder` 内；越界直接跳过该候选。近点与 fallback 都无解时留在原位，100 tick 后重试。

### 5.6 表现、资源与版本元数据

- 音效事件必须用 `{"type": "event"}` 转发原版事件，不能写死 sound id。
- 刷怪蛋模型不能写 `"parent": "item/generated"`，否则按 alpha 生成挤压壳、忽略 `elements`。
- 渲染取模型部件用 `context.getPart(EntityModelLayers.ZOMBIE)`，不是 `bakeLayer`。
- 攻击动画用 `ATTACK_START_AGE = age`，渲染侧按 `age + tickDelta` 插值；不要用 `handSwingProgress`（会被原版挥臂覆盖）。
- Mixin 由 Loom 1.15 的 `remapJar` 重映射，不需要手写 refmap；手写 refmap 会直接报错。
- `fabric.mod.json` 版本区间保持 `>=1.21.1 <1.21.2`，`mixin` 配置 `required: true`、描述符用字符串；未验证的版本应在加载期被拒绝，而不是装上去才崩。
- 旧存档兼容：羊驼遗留的 `Tame` / `ChestedHorse` / `Variant` / `Strength` / `Age` 等标签会被忽略，实体本身可继续用；冒烟断言「不崩且血量 100」必须保持。

### 5.7 村庄教室生成

- `VillageClassroomMixin` 重定向 `StructurePoolGenerator#generatePiece` 中主池 `getElementIndicesInRandomOrder`（`ordinal = 0`）；每个村庄只掷一次 `nextInt(100)`（`CHANCE_PERCENT = 80`、`ROLL_BOUND = 100`），命中就把教室候选插到首位，原版候选保持原洗牌顺序跟在后面。
- 每村最多一间：只有确认本次注入的教室实例出现在 `children` 后才 `markBuilt()`；一旦建成 `shouldOffer()` 永远为 false；每次候选列表最多插一次。不要在「命中」时立刻标记（可能放不下而白占名额）。
- 不要覆盖 `houses.json` 之类的原版池文件，也不要在 `json` 里追加教室元素；注入失败要自然落回普通候选。
- 模板保持小体积：当前用 `plains_small_house_1`（7×7×7），两个 Jigsaw 连接块的 pool 都是 `minecraft:empty`，室内 `(3.5, 1.0, 3.5)` 放姚永寿。不要改回 `plains_library_1`（实测 74 个村庄只有 21 间成功落下）。
- 教室 NBT 必须保留 `id`、`CustomName`、`PersistenceRequired`；不要写 `UUID`，不要用刷怪笼。用户替换 `data/hush/structure/classroom.nbt` 即可换内容，不要改代码里的模板 ID。

## 6. 代码规范

- 缩进沿用 Tab；阈值、距离、时长一律先定义成类顶部常量，注释说明用途，不写魔法数字。
- 注释写「为什么」（尤其是原版兼容、踩坑原因），不写「是什么」；公共方法用 Javadoc 说明契约。
- 日志统一走 `debug(...)`，受 `DEBUG` 开关控制（`HUSH_DEBUG=1` 或 `-Phush.debug=true`）；不要直接 `LOGGER.info`。
- Mixin 回调方法用 `hush$` 前缀；新增注入点要同步 `docs/API.md`。
- 资源 ID 一律用 `Hush.id(...)` 生成，不手写字符串拼接。

## 7. 验证流程

1. `.\gradlew.bat build`：必须 `BUILD SUCCESSFUL`，单测全绿（CI 跑同一条命令）。
2. `.\gradlew.bat runClient`：Mixin 注入失败会在启动或进世界时报 `InvalidMixinException`。
3. 测试世界常残留多只姚永寿（日志会出现多个 `[Yao#id]`），先清场再测：

   ```mcfunction
   /kill @e[type=hush:yao_yongshou]
   /summon hush:yao_yongshou ~ ~ ~
   /give @s hush:yao_yongshou_spawn_egg
   ```

4. 按 [SPEC §10 验收用例](docs/SPEC.md#10-验收用例) 逐条回归，至少覆盖：阶段 1 听觉、24/32 格脱锁、阶段 3/4 永不脱锁、各阶段伤害与穿甲、阶段 4 随机档与增益冷却、回血降档、30 秒（600 tick）退回、刷怪蛋、同类、和平难度、创造模式近战。
5. 教室另见 [SPEC §10.1](docs/SPEC.md#101-村庄教室验收)：`/place template hush:classroom` 验证模板与姚永寿 NBT；新建普通平原村庄验证 80% 与每村最多一间；僵尸/其他群系村庄不应出现。
6. 服务端冒烟按 §3.1 跑：假玩家 23 项断言（CI 门槛 ≥19 项通过），覆盖属性表、旧羊驼 NBT、注视静止与遮挡、Boss 形态、阶段增益、开火日志、口水命中掉血、脱战回血。它只证明「口水能命中且掉血」；具体伤害/穿甲数值受血量上限、抗性、击退影响，CI 上不稳定，仍要手工验。

## 8. 文档维护

- 单一事实来源：行为/数值 → SPEC；接口/ID/资源键 → API；玩家可见功能 → README；本文件只留工程约定。
- 同改同测：改行为先改 SPEC，再改代码，最后补 `CHANGELOG.md`；改 ID/资源键同步 API 与 CHANGELOG；改用户可见功能同步 README。改 `setTarget` / `damage` / `shootAt` / `tryAttack` 时尤其要先改 SPEC。
- 数值写常量名与当前值（如 `SONIC_RANGE`），避免出现「文档 40、代码 32」的漂移。
- 正文用简体中文；ID、类名、方法签名、JSON 字段保持英文原文。完整维护规则见 [docs/README.md](docs/README.md)。

## 9. Git、PR 与 CI

仓库 `hwjsldgj/MC_FirstMob`（public），`main` 受 ruleset「main」保护。用 `gh api repos/hwjsldgj/MC_FirstMob/rulesets` 查看当前规则，下表为 2026-12-20 的实际配置：

| 规则 | 现状 |
| --- | --- |
| 删除 `main` / 强推 | 禁止 |
| 合并方式 | 必须走 Pull Request |
| 审查 | 0 个必需批准；必须解决全部 review 线程；未开启「最后推送需批准」；无 bypass 角色（`--admin` 也绕不过） |
| 必需状态检查 | **已配置**：`build`（`strict_required_status_checks_policy=false`）；CI 未绿不能合，job 名不可改，否则 context 对不上 |
| 允许的合并方式 | merge / squash / rebase（实际统一用 merge，保留提交历史） |
| 合并后 | 自动删源分支（`delete_branch_on_merge=true`）；自动合并关闭 |

> **历史实测**：2026-11-19 规则集曾开启 `require_last_push_approval`，作者 `gh pr merge` 被拒（`the base branch policy prohibits the merge`）；该选项关闭后恢复 `CLEAN`。若重新开启，需要第二个账号批准或先改规则集。

标准流程（大改动一律开分支）：

```powershell
git switch -c fix/xxx                 # 分支前缀同提交前缀
git add -A; git commit -m "fix: ..."
# 本地 build（含单测）通过后再推
git push -u origin fix/xxx
gh pr create --base main              # 标题与正文用中文，写清改动/验证/未覆盖项
# 等 PR 上的 build 检查变绿，再合并
gh pr merge --merge --delete-branch
git switch main; git pull
```

- `gh` 在 `C:\Program Files\GitHub CLI\gh.exe`（不在 PATH，需写全路径）；宿主进程环境缺 `APPDATA` / `LOCALAPPDATA` 时会误报未登录，先设 `$env:APPDATA='C:\Users\90579\AppData\Roaming'`、`$env:LOCALAPPDATA='C:\Users\90579\AppData\Local'`。
- CI 工作流 `.github/workflows/build.yml`，PR 与 `main` push 触发，JDK 21，两个 job：
  - `build`（必需检查）：JSON/语言键校验 → `./gradlew build`（含单测）→ 上传 `hush-*.jar`（排除 `-sources.jar`）；失败时上传测试报告。
  - `smoke`：无头 `runServer` 两阶段 —— ① 用 `ci/smoke-datapack` 验证启动、Mixin、实体注册、summon；② 假玩家脚本（Carpet 1.4.147，SHA-512 校验）跑 23 项断言，`grep -c '^- PASS'` 门槛 ≥19，最后 RCON 停服。纯文档 PR 自动跳过。
- action 按 commit SHA 固定，`runs-on: ubuntu-24.04`，由 dependabot 每周升级。
- PR 正文至少包含：改了什么、怎么验证的、没验证什么。

## 10. 提交规范

- 中文提交信息，前缀 `feat:` / `fix:` / `chore:` / `docs:` / `ci:`。
- 一次提交只做一件事；文档改动单独用 `docs:` 提交。
- 提交前确认 `git status` 干净、`build` 通过。

## 11. 协作方式

- **回答精简**：先给结论与改了哪里。
- **有歧义先问**：数值、触发条件、边界值、适用范围不要猜。
- **启动游戏窗口前先说明**：运行 `runClient` 前用一句话说明是否需要协助，以及 **≤15 字**的启动目的。
- **及时提交**：一轮改动实现并验证通过后立即提交。

## 12. 已知限制

见 [README 的「已知限制」](README.md#已知限制)与 [SPEC §11](docs/SPEC.md#11-已知限制)：自动化只到服务端，具体伤害/穿甲数值、血条、音效、粒子仍需手工或客户端验收；原版资源改名会表现为粉黑格或无声，CI 查不出来。
