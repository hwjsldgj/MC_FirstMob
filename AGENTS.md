# AGENTS.md

给后续接手本项目的 AI / 协作者的工程约定。**改代码前先读这一页**；行为细节与数值以 [docs/SPEC.md](docs/SPEC.md) 为准，本文件只留工程约定、红线与踩坑。

## 项目

Minecraft **1.21.1 Fabric** 模组「肃静」（`hush`），新增生物「姚永寿」（`hush:yao_yongshou`）与刷怪蛋。

- 基类 `PathAwareEntity`（不继承羊驼），保留普通寻路 + `RangedAttackMob` 吐口水；僵尸外形 + 原版僵尸贴图，刷怪蛋是自定义贴图的平面模型（单面、正反共面）
- 四阶段按当前血量取档：<80% 进 Boss、<60% 完全锁定、≤30% 狂暴

行为规则、状态机与数值：**[docs/SPEC.md](docs/SPEC.md)**；注册 ID、Java 接口、资源契约：**[docs/API.md](docs/API.md)**。

## 环境与命令

| 项目 | 值 |
| --- | --- |
| JDK | `D:\pcl\jdk-21`（用 `JAVA_HOME` 指向它；仓库不写 `org.gradle.java.home`，否则他人机器/CI 会直接构建失败） |
| Gradle 缓存 | `D:\pcl\gradle_cache`（`GRADLE_USER_HOME`） |
| Gradle | 9.4.0（Loom 1.15.5 的 `-remap` 插件要求 9.x） |
| 测试世界 | `run/saves/新的世界` |

```powershell
$env:JAVA_HOME='D:\pcl\jdk-21'
$env:GRADLE_USER_HOME='D:\pcl\gradle_cache'
.\gradlew.bat build     # 产物 build/libs/hush-0.1.0-SNAPSHOT.jar
.\gradlew.bat test      # 纯逻辑单测 49 条 / 7 个类，不需要进入游戏（类名与条数见下方代码结构）
.\gradlew.bat runClient # 开发客户端，日志 run/logs/latest.log
```

国内镜像已写进仓库：阿里云 Maven、BMCLAPI、腾讯云 Gradle 发行包。

> 若 gradle / git 写入 `D:\pcl` 被拒，按提示对同一条命令提升权限重试一次；`write` / `edit` 工具不受影响。

## 代码结构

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

## 不变量（改完逐条确认）

1. `targetSelector` 始终为空；反击只由 `damage()` 计数，不靠 `RevengeGoal`。
2. 同类永不被 `setTarget` 接受，口水永不伤害同类。
3. 阶段 1 的远程手段只由愤怒档位决定：警觉吐口水，100 激怒只在 17~24 格放声波；6~16 格仍吐口水。
4. 近战距离内不生成口水（所有阶段 ≤5 格）；声波蓄力开始后必须先打完这一发。
5. 阶段 2+ 不因声音积累愤怒、好奇或声波，但会把被听到的发声者登记为挑衅者；只在挑衅者中索敌，阶段 2 超 32 格脱锁，阶段 3/4 永不因距离脱锁，无挑衅者不索敌。
6. 阶段 4 的 >16~24 格随机档：75% 口水 8 点、25% 声波 12 点，均带击退。
7. 没有幼年、繁殖、骑乘与箱子：基类是 `PathAwareEntity`，`isBaby()` 恒 false，`interactMob` 返回 `PASS`。
8. 音效事件必须用 `{"type": "event"}` 转发原版事件。
9. 刷怪蛋模型不能写 `"parent": "item/generated"`。
10. 口水与近战的伤害类型必须 `scaling: never`；声波用 `minecraft:sonic_boom`。
11. 反击计数只在 `shootAt` / `tryAttack` 命中时扣减。
12. Boss 形态退回只在连续 600 tick 无可攻击目标且没有离线/旁观暂离的挑衅者时发生（`hasPendingProvoker()` 为真则暂停计时等待返回）；退回后血量仍 <80% 时必须重新获得目标才再次变身（`bossFormDormant`）。
13. 护甲每 tick 按阶段重算：5/10/15/20，韧性恒 0；`Attack Damage` 属性基础值同步为阶段基础近战 5/8/8/10，实际命中读取最终属性值（力量 I 在阶段 3/4 实际 +3 → 11/13）；阶段重算必须比较基础值，不能比较被状态效果修饰的最终值。
14. 脱战回血只在玩家 200 tick 未造成伤害且未满血时挂生命恢复 I；满血或被再次打中立即移除。
15. 听觉只有一个愤怒入口：振动是主来源，音效只补"同一动作没有 GameEvent"的声音（2 tick 配对）。
16. 愤怒每玩家独立 0~100、每 20 tick -1；`<30` 冷静、`30~99` 警觉、`100` 激怒；声波进入 100、退出 `<90`。
17. 好奇只在阶段 1 冷静且无目标时触发：看声源 40 tick、40 tick 冷却；目标/声波/Boss 形态出现立即停止。
18. `Vibrations` 必须在服务端每 tick 推 `Vibrations.Ticker.tick`，并在 `updateEventHandler` 把 `EntityGameEventHandler` 交给回调。
19. 部分穿甲只能用 `YaoArmorPiercingDamageSource` + `LivingEntityArmorMixin`，**不要**拆成两次 `damage()`；原因见踩坑 2。
20. 阶段 4 的额外增益由「跌破 30%」事件触发，冷却 1200 tick，可重复；不能每 tick 重刷。
21. 空闲传送落点的 3×3 足迹必须完整位于 `WorldBorder` 内；越界跳过，近点/fallback 都无解时留在原位并在 100 tick 后重试。
22. 平原村庄教室只在普通平原村庄的 `minecraft:village/plains/houses` 主池插入：`ClassroomPolicy.CHANCE_PERCENT = 80`、`ROLL_BOUND = 100`，每个村庄只掷一次；命中后最多建成一间（确认教室已进入 `children` 后不再提供）。不要改成覆盖 `houses.json` 或按权重/槽位重复抽取，那会破坏 80% 与每村最多一间。
23. `data/hush/structure/classroom.nbt` 当前是占位（原版 `plains_small_house_1` 复制件，两个 Jigsaw 的池置为 `minecraft:empty`，室内加姚永寿实体）；实体 NBT 必须保留 `id = hush:yao_yongshou`、`CustomName = {"text":"姚永寿"}`、`PersistenceRequired:1b`、无 `UUID`、不用刷怪笼。用户自制教室直接覆盖该文件，别改代码里的模板 ID。
24. 离线/旁观保留、死亡清除：`YaoYongshouEntity.forgetInvalidPlayers` 的账本谓词是 `player == null || player.isAlive()`——离线（找不到玩家）和旁观（仍存活）都**保留** `anger`/`provokers`/听觉记忆，只清指向他们的当前目标、反击/攻击者、`sonicTarget`、阶段 3/4 `lockTarget`、Boss 声波节拍与寻路；返回后阶段 1 从冻结的愤怒继续、Boss 凭保留的挑衅者资格重新锁定。`AngerLedger.decayIfDue(..., active)` 只衰减在线、存活且非旁观玩家，离线/旁观愤怒冻结。玩家死亡由 `ServerLivingEntityEvents.AFTER_DEATH` 即时调用 `forgetPlayerOnDeath(uuid)` 清空该玩家全部账本与实体引用（tick 账本清理只对在线已死亡者兜底），不依赖离线清理。`clearHearing()` 只清愤怒/听觉/限频记忆，**不得**清 `provokers`。
25. 未攻击过姚永寿且未发出被它听到声音的玩家不得被索敌：阶段 1 只由愤怒/受击反击产生目标；阶段 2+ 的 `resolveBossTarget` 只能从 `ledger.isProvoker(uuid)` 的玩家中选（`nearestProvoker` / `getEligibleProvoker`），不得回退到任意 `nearestPlayer()`。挑衅者资格不随愤怒衰减；离线、旁观、退出 Boss（`clearHearing`）都保留，只随玩家死亡（AFTER_DEATH）或服务器关闭清空，愤怒与资格不写 NBT。Boss 阶段存在离线/旁观挑衅者时 `hasPendingProvoker()` 使 `updateBossFormRevert` 暂停退回计时等待返回；没有可用/暂离挑衅者且连续 600 tick 无目标才退回。Boss 听声只登记资格，不加愤怒/好奇。阶段 3/4 的近战实际伤害必须读取最终 `GENERIC_ATTACK_DAMAGE` 属性（含力量 I 的 +3），不能直接拿 `CombatProfile.meleeDamage`；阶段属性重算必须比较基础值，不能比较被力量修饰的最终值。

完整的判定条件、阈值与验收用例见 [docs/SPEC.md](docs/SPEC.md)。

## 代码规范

- 缩进沿用 Tab；阈值、距离、时长一律先定义成类顶部常量，注释说明用途，不写魔法数字。
- 注释写"为什么"（尤其是原版兼容、踩坑原因），不写"是什么"；公共方法用 Javadoc 说明契约。
- 日志统一走 `debug(...)`，受 `DEBUG` 开关控制；不要直接 `LOGGER.info`。
- Mixin 回调方法用 `hush$` 前缀；新增注入点要同步 `docs/API.md`。
- 资源 ID 一律用 `Hush.id(...)` 生成，不手写字符串拼接。

## 踩过的坑（别改回去）

1. **和平难度伤害**：`PlayerEntity.damage` 会把 `isScaledWithDifficulty()` 的伤害清零，所以口水和近战都用自定义伤害类型（`yao_spit` / `yao_melee`），`"scaling": "never"`。
2. **部分穿甲不能拆两次伤害**：同一 tick 第二次 `damage()` 会走无敌帧被吞。用 `LivingEntityArmorMixin` 在 `applyArmorToDamage` 里先减穿甲值、RETURN 时加回。
3. **击退方向**：`LivingEntity.takeKnockback(strength, x, z)` 内部会取反，要传「从目标指向攻击者」的向量。
4. **属性缺失**：`MobEntity` 默认没有 `GENERIC_ATTACK_DAMAGE`（换基类前是羊驼没有）；`ModEntities` 里必须补（基值 5），近战才不会崩。
5. **渲染取值**：模型层用 `context.getPart(EntityModelLayers.ZOMBIE)`，不是 `bakeLayer`。
6. **空闲传送**：偏角随机在 35°~145°（左右随机，**不要出现正前方**），半径 18~22 格，落点必须 3×3×4 空地；找不到就退到 48~64 格外，5 秒后重试。
7. **攻击动画**：别依赖 `handSwingProgress`；命中时把 `ATTACK_START_AGE` 写成 `this.age`，渲染端按 `age + tickDelta` 插值。
8. **刷怪蛋模型**：不能写 `"parent": "item/generated"`，否则按 alpha 生成挤压壳、忽略 `elements`。
9. **mixin 配置**：Loom 1.15 在 `remapJar` 阶段重映射方法名，**不需要 refmap**；手写 `"refmap"` 反而报错。
10. **近战抢目标**：`CloseMeleeGoal` 必须在 `canStart` 和 `shouldContinue` 里都卡 5 格。
11. **刷怪蛋生成幼体（换基类前）**：`isBaby`/`getBreedingAge`/`setBreedingAge` 与 `createChild` 两条路径都要堵；现在基类是 `PathAwareEntity`，没有这些接口，别再覆写或把繁殖/幼年加回来。
12. **反击停不下来**：换基类前 `LlamaEntity` 的 `targetSelector` 里有 `SpitRevengeGoal`，它会在清空目标后立刻锁回上次攻击者；现在虽已换 `PathAwareEntity`，`initGoals` 仍先 `goalSelector.clear` / `targetSelector.clear` 再重建，不要改回继承羊驼。
13. **属性表要自己补**：换基类后 `MobEntity` 没有羊驼的移动/跟随/台阶/摔伤，`ModEntities` 必须补齐 `movement_speed 0.175`、`follow_range 40`、`step_height 1`、`safe_fall_distance 6`、`fall_damage_multiplier 0.5`；`initAttributes(Random)` 的旧覆盖要删掉（新基类没有这个方法）。
14. **振动事件不是同一 tick 到达**：按距离延迟；音效补充靠 `accepts` 同 tick 标记 + `undoSupplementIfAny` 回滚。
15. **阶段回退**：回血跨过阈值只降阶段与撤增益，不直接退出 Boss 形态；退出只走 600 tick 无目标且无暂离挑衅者，退回时保留挑衅者资格。
16. **掉落经验固定 500**：`getXpToDrop` 直接返回 `BOSS_XP_REWARD`，非 Boss 形态也一样；要改先改 SPEC 与 README。
17. **注视遮挡按碰撞箱算**：`isWatchedByPlayer` 每 5 tick 用 `RaycastContext.ShapeType.COLLIDER` 射线一次，玻璃、树叶也会挡住；别改成每 tick 射线，也别改成只看距离与夹角。
18. **冒烟只证明口水能命中**：假玩家切生存、站在口水档，断言血量下降；具体伤害与穿甲数值受上限/抗性/击退影响，CI 上不稳定，仍要手工验。
19. **版本区间与 Mixin 绑定**：`fabric.mod.json` 写 `>=1.21.1 <1.21.2`（只在 1.21.1 验证过），Mixin 为字符串描述符且 `required: true`；未验证版本会在加载期被拒，不要用「应该兼容」往宽了写。
20. **冒烟世界必须是超平坦**：注视遮挡断言依赖 0,0 附近是空气；`run/server.properties` 不写 `level-type=minecraft:flat` 时玩家会埋在默认地形里，射线永远被挡、`GAZE` 不触发。CI 与本地要写同一份。
21. **旧存档的羊驼标签**：`Tame`/`ChestedHorse`/`Variant`/`Strength`/`Age` 在新基类下没有对应字段，读档时会被忽略；冒烟用带这些标签的 `summon` 守住「不崩、血量仍 100」。
22. **教室别只改 `houses.json`**：原版房屋池只按权重反复抽取，保证不了「每村 80%、最多一间」。`VillageClassroomMixin` 重定向的是 `StructurePoolBasedGenerator$StructurePoolGenerator#generatePiece` 里主池的 `getElementIndicesInRandomOrder`（`ordinal = 0`）；命中后把教室放在候选首位让原版碰撞逻辑尝试，下一轮看到 `children` 已有该元素就封顶。不要往 `json` 里追加教室元素或在命中后立刻 `markBuilt()`（教室可能放不下而白占名额）。
23. **占位模板要小，且清空 Jigsaw 池**：教室占位最终用 `plains_small_house_1`（7×7×7）。复制 NBT 后把 `building_entrance`（`[0,0,3]`）与 `bottom`（`[3,0,3]`）两个 Jigsaw 的 `pool` 都改成 `minecraft:empty`：前者不再向外接街道，后者不再生成村民；`name`/`target`/`joint`/`final_state` 保留，室内 `(3.5, 1.0, 3.5)` 放姚永寿。**别改回大占位的 `plains_library_1`（11×10×17）**：实测 74 个普通平原村庄只有 21 间真正落下（大量命中后放不下）；换小房屋后同一批 74 村 64 间、64 次命中全部落下。自制教室也建议只保留朝街的 `building_entrance`，不放刷怪笼、不写 `pool = village/plains/streets`。
24. **离线/旁观不是清除，死亡才是**：不要把离线/旁观玩家传给 `retainPlayers` 当成该清除——实体账本谓词只拒绝在线已死亡者（`player == null || player.isAlive()`），死亡由 `AFTER_DEATH` 调 `forgetPlayerOnDeath(uuid)` 清 `anger`/`provokers`/全部记忆与目标引用，覆盖死亡后立刻断开。离线/旁观只清实体级目标引用（`dropInvalidTarget`）并保留账本；`decayIfDue` 必须传活跃谓词冻结他们的愤怒；`clearHearing()` 不能清 `provokers`；Boss 退回要等 `hasPendingProvoker()` 的离线/旁观挑衅者返回。Carpet 假玩家的 `/kill` 直接断开、不触发玩家 `onDeath`，可用来模拟纯离线；真实死亡测试用致命 `/damage ... minecraft:generic_kill` 触发 `AFTER_DEATH`（日志 `HEARING forget`）。验收用 A17/A24/A33/A34/A38/A39。
25. **力量 I 必须真的进近战伤害**：`tryAttack` 自定义伤害类型里不能用表值 `meleeDamage()` 作为结算伤害，必须读取 `getAttributeValue(GENERIC_ATTACK_DAMAGE)`；否则阶段 3/4 虽显示力量 I、属性面板也显示 11/13，实际命中仍是 8/10。`updateFormAttributes` 的早退比较也必须用 `getBaseValue()`，拿 `getAttributeValue()` 比较会因力量修饰每 tick 误判，把 `FORM` 调试日志刷爆。`ensureInfiniteEffect` 返回 `addStatusEffect` 的真实结果。验收用 A37 与 `fake_player_smoke.py` 的阶段 2/3 断言。
26. **Boss 不得回退到任意最近玩家**：`nearestPlayer()` 还服务于空闲跟随/注视，不能直接改它的含义；Boss 索敌用 `nearestProvoker` / `getEligibleProvoker` / `isEligibleProvoker`。阶段 2+ 的 `YaoVibrationCallback.accepts` 不能再因 `bossForm` 直接拒绝，`dispatchSupplement` 也不能跳过 Boss，否则「发出声音」的玩家永远不会成为 Boss 可锁定目标；但 Boss 分支只能 `markProvoker`，不要写 `anger`/配对/好奇。挑衅者资格在 `clearHearing()`、离线、旁观期间都保留（仅死亡事件或关服清除）；Boss 无可用目标但有离线/旁观挑衅者时由 `hasPendingProvoker()` 暂停退回计时。验收用 A34–A36、A38、A39 与本地 R4/R5 回归。

## 验证流程

1. 按上文命令跑 `build`：必须 `BUILD SUCCESSFUL`，`test` 全绿（CI 跑同一条命令）。
2. `runClient`：mixin 注入失败会在启动/进世界时报 `InvalidMixinException`。
3. 测试命令：

   ```mcfunction
   /kill @e[type=hush:yao_yongshou]
   /summon hush:yao_yongshou ~ ~ ~
   /give @s hush:yao_yongshou_spawn_egg
   ```

4. 按 [docs/SPEC.md 的验收用例](docs/SPEC.md#10-验收用例) 逐条回归，至少覆盖：阶段 1 听觉、24/32 格脱锁、阶段 3/4 永不脱锁、各阶段伤害与穿甲、阶段 4 随机档与增益冷却、回血降档、30 秒（600 tick）退回、刷怪蛋、同类、和平难度、创造模式近战。
   教室另见 [SPEC §10.1](docs/SPEC.md#101-村庄教室验收)：`/place template hush:classroom` 验证模板与姚永寿 NBT；新建普通平原村庄验证 80% 与每村最多一间；僵尸/其他群系村庄不应出现。

> 测试世界里常残留多只姚永寿（日志会出现多个 `[Yao#id]`），先 `/kill` 再测。

## 文档维护

- 行为 / 数值以 [docs/SPEC.md](docs/SPEC.md) 为唯一事实来源：先改 SPEC，再改代码，最后补 `CHANGELOG.md`；接口 / 注册 ID / 资源键同步 [docs/API.md](docs/API.md)；用户可见功能同步 `README.md` 的「玩法速览」；改 `setTarget` / `damage` / `shootAt` / `tryAttack` 时尤其要先改 SPEC。
- 正文用简体中文；ID、类名与 JSON 字段保持英文；完整维护规则见 [docs/README.md](docs/README.md)。

## 协作方式

- **回答精简**：先给结论与改了哪里。
- **有歧义先问**：数值、触发条件、边界值、适用范围不要猜。
- **启动游戏窗口前先说明**：运行 `runClient` 前用一句话说明是否需要协助，以及 **≤15 字**的启动目的。
- **及时提交**：一轮改动实现并验证通过后立即提交。

## 分支与合并（GitHub）

仓库 `hwjsldgj/MC_FirstMob`（public），`main` 受 ruleset「main」保护。
用 `gh api repos/hwjsldgj/MC_FirstMob/rulesets` 查看当前规则，以下为 2026-11-19 的实际配置：

| 规则 | 现状 |
| --- | --- |
| 删除 `main` | 禁止 |
| 非快进推送（强推） | 禁止 |
| 合并方式 | 必须走 Pull Request |
| 审查 | 0 个必需批准；必须解决全部 review 线程；未开启「最后推送需批准」；无 bypass 角色 |
| 必需状态检查 | **已配置**：`build`（`strict_required_status_checks_policy=false`）；CI 未绿不能合，job 名不可改，否则 context 对不上 |
| 允许的合并方式 | merge / squash / rebase（实际统一用 merge，保留提交历史） |
| 合并后删源分支 | 是（`delete_branch_on_merge=true`）；自动合并关闭 |

> **历史实测**：2026-11-19 规则集曾开启 `require_last_push_approval`，作者 `gh pr merge` 被拒：
> `the base branch policy prohibits the merge`；该选项关闭后恢复 `CLEAN`。
> 当前 `bypass_actors` 为空、`current_user_can_bypass=never`，`--admin` 也无法绕过。

标准流程：

```powershell
git switch -c fix/xxx                 # 大改动一律开分支
git add -A; git commit -m "fix: ..."
# 本地 build（含单测）通过后再推
git push -u origin fix/xxx
gh pr create --base main               # 标题与正文用中文，写清改动/验证/未覆盖项
# 等 PR 上的 build 检查变绿，再合并
gh pr merge --merge --delete-branch
git switch main; git pull
```

- CI 工作流：`.github/workflows/build.yml`，PR 与 `main` push 都触发，JDK 21，两个 job：
  - `build`（必需检查）：JSON/语言键校验 → `./gradlew build`（含单测）→ 上传 `build/libs/hush-*.jar`（排除 `-sources.jar`）；失败时上传测试报告。
  - `smoke`：无头 `runServer`，两个阶段。① 用 `ci/smoke-datapack` 在启动后 summon 实体并打印 `HUSH_SMOKE_*` 标记，断言 Mixin 与实体注册未在加载时报错；② 标记出现后跑 `ci/fake_player_smoke.py`：下载固定 **Carpet 1.4.147**（`ci/fetch_carpet.py`，SHA-512 校验）用 `/player` 造真玩家，共 **23 项**断言（属性表、旧羊驼 NBT 忽略、注视静止与背对对照、注视遮挡、Boss 形态、阶段 2 抗性/速度无限时长、阶段 2/3/4 护甲与体型、阶段 3 力量无限时长与攻击力 11、阶段 4 增益、开火日志、口水命中掉血、脱战回血）；报告写 `build/smoke-report.txt` 并作为 artifact 上传；驱动脚本自己发 `stop`，超时由 `ci/rcon_stop.py` 兜底；只改 `docs/**` 或 `*.md` 的 PR 自动跳过该 job。
- 本地复现冒烟：`mkdir run/smoke/datapacks` → 复制 `ci/smoke-datapack` 进去 → `python ci\fetch_carpet.py`（拉 Carpet 到 `run/mods`） → `run/eula.txt` 写 `eula=true` → `server.properties` 设 `level-name=smoke`、`enable-rcon=true`、`rcon.port=25575`、`rcon.password=hush-smoke`、`level-type=minecraft\:flat` → `$env:HUSH_DEBUG='1'` → `.\gradlew.bat runServer`；看到 `HUSH_SMOKE_DONE` 后在 `ci` 目录跑 `python fake_player_smoke.py --report ..\build\smoke-report.txt --log ..\run\logs\latest.log`（它自己停服）；只想手动看时用 `python ci\rcon_cmd.py 127.0.0.1 25575 hush-smoke --file <命令文件>`。
- PR 正文至少包含：改了什么、怎么验证的、没验证什么。

## 提交规范

- 中文提交信息，前缀：`feat:` / `fix:` / `chore:` / `docs:` / `ci:`
- 提交前确认 `git status` 干净、`build` 通过
- 一次提交只做一件事；文档改动单独用 `docs:` 提交
- **大改动一律走分支 + PR**：分支前缀同提交前缀，流程见上一节。

## 已知限制

见 README 的「已知限制」与 [docs/SPEC.md §11](docs/SPEC.md#11-已知限制)。
