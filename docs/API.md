# 接口文档（API）

本文件记录注册 ID、主要 Java 入口、Mixin 和资源路径；行为以 [SPEC](SPEC.md) 为准。

## 1. 模块标识

- 模组 ID：`hush`；入口：`com.example.hush.Hush`。
- 客户端入口：`com.example.hush.client.HushClient`。
- 版本：`gradle.properties` 的 `version`（当前 `1.0.0-beta.1`）；`fabric.mod.json` 用 `${version}`。
- 依赖：Minecraft `>=1.21.1 <1.21.2`，Fabric Loader `>=0.20.1`，Fabric API `>=0.116.17`，Java 21。

## 2. 注册表 ID

| 类型 | ID | 说明 |
| --- | --- | --- |
| 实体 | `hush:yao_yongshou` | 姚永寿 |
| 实体 | `hush:yao_spit` | 口水弹体 |
| 物品 | `hush:yao_yongshou_spawn_egg` | 刷怪蛋 |
| 伤害类型 | `hush:yao_spit` | 口水；`scaling: never` |
| 伤害类型 | `hush:yao_melee` | 近战；`scaling: never` |
| 伤害类型 | `hush:yao_dash` | 冲刺接触；`scaling: never`；死亡提示 `death.attack.yao_dash` |
| 伤害类型 | `hush:yao_judgment` | 无伤声波处决；`scaling: never`；死亡提示 `death.attack.yao_judgment` |
| 结构模板 | `hush:classroom` | 平原村庄教室 |
| 音效事件 | `hush:entity.yao_yongshou.ambient/hurt/death/spit/sonic_charge/sonic_boom` | 字幕与本地化键见资源 |

## 3. Java 接口

### 3.1 `Hush`

- `MOD_ID = "hush"`、`LOGGER`。
- `onInitialize()`：注册实体、物品、音效；监听 `ServerLivingEntityEvents.AFTER_DEATH`，对已加载姚永寿调用 `forgetPlayerOnDeath(uuid)`；把刷怪蛋加入创造模式刷怪蛋页签。
- `id(String path)`：生成 `hush:` 命名空间 `Identifier`。

### 3.2 `YaoYongshouEntity`

公开常量与查询：

- `MELEE_DAMAGE_TYPE`、`DASH_DAMAGE_TYPE`、`JUDGMENT_DAMAGE_TYPE`：伤害类型键。
- `isDashing()`、`isSonicBarrageActive()`：服务端内存状态查询。
- `isBossForm()`、`isSonicMode()`、`isChargingSonic()` 等只读状态供 Goal/客户端使用。
- `onDealtDamageToPlayer(PlayerEntity, boolean sonic)`：包内统一入口；实际伤害后重置无伤声波计时，`sonic=true` 时计声波命中。
- `forgetPlayerOnDeath(UUID)`：死亡事件入口；清账本、目标、硬锁、攻击者、声波状态与寻路。
- `getXpToDrop()`：固定 500。

关键内部职责：

- `updateFormState()`：按血量进入 Boss、切换阶段、维护护甲/攻击/增益、触发阶段 4 事件。
- `updateBossCombat()` / `tickNonBossCombat()`：Boss 与阶段 1 战斗编排。
- `updateBossSonic()` / `updateSonicMode()` / `fireSonicBoom()`：声波蓄力、开炮、粒子、击退和目标通知。
- `updateSonicBarrageClock()` / `updateSonicBarrageAttack()`：无伤声波计时、升级、处决。
- `tryClearBossEntry()` / `tryClearPhase4()` / `clearAreaAboveSupport()`：入场清场。
- `tryStartDash()` / `beginDash()` / `updateDash()` / `travelDash()` / `finishDash()`：冲刺。
- `damage()`、`tryAttack()`、`shootAt()`、`tryShootAt()`、`setTarget()`：战斗入口与伤害守卫。
- `writeCustomDataToNbt()` / `readCustomDataFromNbt()`：只持久化 `BossForm`、`BossFormDormant`。

### 3.3 `YaoYongshouSpitEntity`

- 继承 `LlamaSpitEntity`；`DAMAGE_TYPE = hush:yao_spit`。
- `setAttack(float damage, float piercing, double knockback)`：发射方按阶段写入参数。
- `onEntityHit`：客户端、发射者、同类、非生物不结算；伤害走 `YaoArmorPiercingDamageSource`；实际命中玩家且 `damage()` 为 true 时通知 `YaoYongshouEntity.onDealtDamageToPlayer(player, false)`；击退不受伤害是否生效影响。

### 3.4 伤害源

- `YaoArmorPiercingDamageSource`：4 参构造 `(type, source, attacker, piercing)`；`getPiercing()` 返回不参与护甲减伤的点数；由 `LivingEntityArmorMixin` 在护甲结算前后拆开处理。
- `YaoJudgmentDamageSource`：处决用伤害源，死亡提示 `hush:yao_judgment`；对护甲、附魔和无敌标签做绕过处理，并在处决流程中对仍存活目标兜底击杀。

### 3.5 纯逻辑类

| 类 | 关键接口 |
| --- | --- |
| `CombatProfile` | 阶段、伤害、穿甲、击退、距离表；`phaseFor`、`armor`、`meleeDamage`、`meleePiercing`、`spitDamage`、`spitPiercing`、`spitKnockback`、`sonicDamage`、`spitRange`、`sonicMinRange`、`sonicMaxRange`、`chaseStopRange`、`giveUpRange` |
| `AttackBand` | `forDistance(phase, distanceSquared)` → `MELEE` / `SPIT` / `RANDOM` / `SONIC` / `CHASE_ONLY` |
| `SonicCycle` | `CHARGE_TICKS = 34`、`INTERVAL_TICKS = 160`、`intervalTicks()`、`setIntervalTicks(int)`、`tick()`、`isIdle()`、`isCharging()`、`reset()` |
| `SonicBarrage` | `NO_DAMAGE_TICKS = 1200`、`ESCALATION_TICKS = 1000`、`REQUIRED_HITS = 2`、`EXECUTION_SHOTS = 3`、`activationTicks(phase)`、`escalationTicks(phase)`、`observe(UUID)`、`advance()`、`advance(int phase)`、`onDamageDealt(UUID, boolean)`、`onSonicMiss()`、`completeExecution()`、`reset()`、`isActive()`、`isEscalated()`、`damageMultiplier()`、`isExecutionPending()`、`noDamageShots()`、`target()`、`noDamageTicks()`、`hits()` |
| `DashState` | `STUCK_WINDOW_TICKS = 200`、`STUCK_DISPLACEMENT = 0.1`、`MAX_DASH_TICKS = 600`、`tickChase(boolean, x, z)`、`tickDash()`、`endDash()`、`resetStuckWindow()`、`isDashing()`、`dashTicks()` |
| `ClearArea` | `BOSS_HALF_EXTENT = 2`、`BOSS_CENTER_ABOVE_SUPPORT = 3`、`PHASE4_HALF_EXTENT = 3`、`PHASE4_CENTER_ABOVE_SUPPORT = 4`、`region(...)`、`BOSS_REGION`、`PHASE4_REGION`、`Offset` |
| `ClearCooldown` | `TICKS = 900`、`tryBoss(now)`、`tryPhase4(now)`、`bossReadyAt()`、`phase4ReadyAt()` |
| `ArmorPiercing` | `effective(piercing, originalDamage)`、`armorSubject(originalDamage, effective)`、`restore(armoredDamage, effective)` |
| `GazeWatch` | `isWatching(dx, dy, dz, lx, ly, lz, distance)`、`MAX_ANGLE_DEGREES = 60`、`MAX_RANGE = 32` |
| `AngerLedger` | `anger`、`addAnger`、`setAnger`、`markProvoker`、`isProvoker`、`anyProvoker`、`retainPlayers`、`decayIfDue`（含 active 谓词重载）、`clearHearing`、`markEventHeard`、`markSupplement`、`rollbackSupplement`、`allowMinorNoise` |
| `ClassroomPolicy` | `CHANCE_PERCENT = 80`、`ROLL_BOUND = 100`、`decide`、`isUndecided`、`shouldOffer`、`markBuilt`、`isBuilt` |
| `TeleportSearch` | 传送落点搜索（3×3×4 空地 + 世界边界足迹） |

### 3.6 注册类

- `ModEntities.YAO_YONGSHOU`、`ModEntities.YAO_SPIT`、`ModEntities.register()`：注册实体与默认属性。
- `ModItems.YAO_YONGSHOU_SPAWN_EGG`、`ModItems.register()`。
- `ModSounds`：6 个 `SoundEvent` 与 `register()`。

### 3.7 客户端

- `HushClient`：注册 `YaoYongshouRenderer` 与口水渲染（复用原版 `LlamaSpitEntityRenderer`）。
- `YaoYongshouModel`：僵尸模型，支持攻击动画（`ATTACK_START_AGE`）。

### 3.8 Mixin

- `LivingEntityArmorMixin`：在 `applyArmorToDamage` 的 `HEAD` 计算并保存有效穿甲，`RETURN` 加回；同一伤害只调用一次。
- `PlayerSoundMixin`：对没有 GameEvent 的音效做 2 tick 补充，潜行时关闭；官方振动到达时撤回补充副作用。
- `VillageClassroomMixin`：重定向平原村庄房屋池候选，按村庄 80% 概率最多注入一间教室。

## 4. 资源与数据契约

- `assets/hush/sounds.json`：6 个音效事件均用 `{"type": "event"}` 转发原版声音，字幕键为 `subtitles.hush.entity.yao_yongshou.*`。
- `assets/hush/lang/zh_cn.json`、`en_us.json`：键必须成对；实体、刷怪蛋、6 条字幕、4 条死亡提示（`yao_spit`/`yao_melee`/`yao_dash`/`yao_judgment`）。
- `assets/hush/models/item/yao_yongshou_spawn_egg.json`：不能使用 `item/generated` parent。
- `data/hush/damage_type/*.json`：`yao_spit`、`yao_melee`、`yao_dash`、`yao_judgment`；`message_id` 与文件名一致，`scaling: never`。
- `data/hush/structure/classroom.nbt`：教室模板；实体 `CustomName`、`PersistenceRequired:1b`、无 `UUID`、无刷怪笼。
- `fabric.mod.json` 混入配置 `hush.mixins.json`；Mixin 由 Loom 重映射，不需要手写 refmap。

## 5. 稳定度与兼容性

- 模组 ID、实体 ID、物品 ID、伤害类型、音效事件与结构模板 ID 为对外契约；改 ID 需记录破坏性变更。
- 行为规则以 [SPEC](SPEC.md) 为准；本文件的内部方法签名可随重构调整。
- 旧存档的羊驼遗留标签会被忽略；旧 `firstmob:` 实体不再注册。
- 部分穿甲通过 Mixin 修改原版护甲结算，与同样修改 `applyArmorToDamage` 的模组可能冲突。

## 6. 扩展指南

### 新增/调整音效

1. 在 `ModSounds` 注册新 `SoundEvent`。
2. 在 `sounds.json` 添加 `{"type": "event"}` 转发，必要时添加中英文字幕键。
3. 如需愤怒/警告音，可在 SPEC 与 PITFALLS 同步说明；不要直接覆盖原版资源文件。

### 调整阶段数值

1. 先改 [SPEC](SPEC.md) 的数值表与验收。
2. 改 `CombatProfile` 与对应测试（`CombatProfileTest`、`AttackBandTest`）。
3. 同步 README 数值速览。

### 部分穿甲

只使用 `YaoArmorPiercingDamageSource` + `LivingEntityArmorMixin`；不要拆成两次 `damage()`。有效穿甲必须按护甲结算前伤害封顶并保存，`RETURN` 时原样加回。

### 替换教室模板

直接用新的 NBT 覆盖 `data/hush/structure/classroom.nbt`，保持模板 ID 与实体 NBT 约束；不需要改代码。

## 7. 调试与排障

- 调试日志：JVM 系统属性 `-Dhush.debug=true`；Gradle `runServer` 可用环境变量 `HUSH_DEBUG=1` 或 `-Phush.debug=true`。日志前缀 `[Yao#<id>]`，含 `TRIGGER`、`SHOOT`、`SONIC barrage enter/fire/escalate/anger/execute/exit`、`CLEAR boss/phase4`、`DASH start/clear/contact/end`、`CLASSROOM` 等。
- 进世界先 `/kill @e[type=hush:yao_yongshou]` 再 `/summon hush:yao_yongshou ~ ~ ~`。
- 启动报 `InvalidMixinException`：检查目标方法签名与 `hush.mixins.json`。
- 穿甲无效：检查 `LivingEntityArmorMixin` 是否加载、伤害源是否为 `YaoArmorPiercingDamageSource`。
- 和平难度无伤害：检查口水/近战伤害类型是否为 `scaling: never`；声波使用 `minecraft:sonic_boom`，和平难度为 0。
- 村庄教室不出现：检查是否普通平原村庄、`hush:classroom` 模板是否存在、`VillageClassroomMixin` 是否注入。
