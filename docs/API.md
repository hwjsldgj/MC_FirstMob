# 接口文档（API）

面向二次开发与维护：本模组对外暴露了什么、这些接口的契约是什么、哪些可以随便改。
行为与数值规则见 [SPEC.md](SPEC.md)，工程约定见 [AGENTS](../AGENTS.md)。

## 1. 模块标识

| 项 | 值 |
| --- | --- |
| Mod ID | `hush` |
| 中文名 | 肃静 |
| 英文名 | Hush |
| Maven 坐标 | `com.example.hush:hush`（版本取自 `gradle.properties` 的 `version`） |
| 入口类（main） | `com.example.hush.Hush` |
| 入口类（client） | `com.example.hush.client.HushClient` |
| Mixin 配置 | `hush.mixins.json`（由 `fabric.mod.json` 的 `mixins` 引用） |
| Java 包根 | `com.example.hush` |
| 支持版本 | Minecraft 1.21.1 / Fabric Loader ≥ 0.20.1 / Java ≥ 21 / Fabric API ≥ 0.116.17 |

## 2. 注册表 ID

### 2.1 实体与物品

| 注册表 | ID | Java 常量 | 说明 |
| --- | --- | --- | --- |
| `Registries.ENTITY_TYPE` | `hush:yao_yongshou` | `ModEntities.YAO_YONGSHOU` | `MISC`，碰撞箱 0.6 × 1.95（Boss 形态 2 倍后 1.2 × 3.9），眼高 1.62，追踪范围 10；默认属性（`max_health = 100`、移速/跟随/台阶/落地等）见 [SPEC §2](SPEC.md#2-实体基线) |
| `Registries.ITEM` | `hush:yao_yongshou_spawn_egg` | `ModItems.YAO_YONGSHOU_SPAWN_EGG` | `SpawnEggItem`，蛋色 `0x8A6D3B` / `0x5C4033`，进「刷怪蛋」页签 |

### 2.2 音效事件

均在 `ModSounds` 中注册，实际声音通过 `assets/hush/sounds.json` 转发原版事件。

| ID（省略前缀 `hush:`） | Java 常量 | 转发到 |
| --- | --- | --- |
| `entity.yao_yongshou.ambient` | `YAO_AMBIENT` | `minecraft:entity.llama.ambient` |
| `entity.yao_yongshou.hurt` | `YAO_HURT` | `minecraft:entity.llama.hurt` |
| `entity.yao_yongshou.death` | `YAO_DEATH` | `minecraft:entity.llama.death` |
| `entity.yao_yongshou.spit` | `YAO_SPIT` | `minecraft:entity.llama.spit` |
| `entity.yao_yongshou.sonic_charge` | `SONIC_CHARGE` | `minecraft:entity.warden.sonic_charge` |
| `entity.yao_yongshou.sonic_boom` | `SONIC_BOOM` | `minecraft:entity.warden.sonic_boom` |

### 2.3 伤害类型

| ID | Java 常量 | 文件 | 用途 |
| --- | --- | --- | --- |
| `hush:yao_spit` | `YaoYongshouSpitEntity.DAMAGE_TYPE` | `data/hush/damage_type/yao_spit.json` | 口水；`scaling: never` |
| `hush:yao_melee` | `YaoYongshouEntity.MELEE_DAMAGE_TYPE` | `data/hush/damage_type/yao_melee.json` | 近战；`scaling: never` |
| `hush:yao_dash` | `YaoYongshouEntity.DASH_DAMAGE_TYPE` | `data/hush/damage_type/yao_dash.json` | 冲刺接触伤害；`scaling: never`，死亡信息键 `death.attack.yao_dash` |
| `hush:yao_judgment` | `YaoYongshouEntity.JUDGMENT_DAMAGE_TYPE` | `data/hush/damage_type/yao_judgment.json` | 无伤声波处决伤害；`scaling: never`，死亡信息键 `death.attack.yao_judgment` |

部分穿甲不再新增伤害类型：由 `YaoArmorPiercingDamageSource` 携带穿甲值，经 `LivingEntityArmorMixin` 在护甲结算前后拆开处理。

## 3. Java 接口

### 3.1 `Hush`

```java
public class Hush implements ModInitializer {
    public static final String MOD_ID = "hush";
    public static final Logger LOGGER;
    public static Identifier id(String path);
    public void onInitialize();
}
```

`onInitialize()` 按 `ModEntities` → `ModItems` → `ModSounds` 顺序注册，并把刷怪蛋加入创造页签；同时注册 Fabric `ServerLivingEntityEvents.AFTER_DEATH`，玩家死亡时对全部已加载世界里的姚永寿调用 `forgetPlayerOnDeath(player.getUuid())`（即时清空该玩家的资格/愤怒/记忆与指向他的目标/硬锁）。

### 3.2 `YaoYongshouEntity`

`public class YaoYongshouEntity extends PathAwareEntity implements Vibrations, RangedAttackMob`

#### 构造与静态入口

| 成员 | 签名 | 契约 |
| --- | --- | --- |
| 构造函数 | `YaoYongshouEntity(EntityType<? extends PathAwareEntity>, World)` | 由 `EntityType` 工厂调用；创建振动回调与 `EntityGameEventHandler` |
| 音效入口 | `public static void onPlayerSound(PlayerEntity, SoundEvent)` | 仅服务端；由 `PlayerSoundMixin` 在 `playSound` HEAD 调用；客户端、死亡/旁观、`.death` 音效与潜行玩家（`bypassesSteppingEffects`）不进入补充通道（潜行时该玩家整条音效补充关闭，振动主通道不受影响） |
| 振动接口 | `getVibrationListenerData()` / `getVibrationCallback()` | 半径 20、标签 `GameEventTags.WARDEN_CAN_LISTEN` |
| 事件注册 | `updateEventHandler(BiConsumer<EntityGameEventHandler<?>, ServerWorld>)` | 不调用收不到 GameEvent |

#### 覆写方法

| 方法 | 契约 |
| --- | --- |
| `tick()` | 服务端推进振动；自身死亡/死亡动画期间（`!isAlive()`）提前返回，不再推进阶段、声波或索敌；存活时每 tick 计算阶段、护甲、增益、Boss 血条；账本只清确认已死亡玩家，离线/旁观玩家的愤怒（冻结衰减）与挑衅者资格保留；指向离线/旁观/死亡玩家的当前目标、反击状态、`getAttacker()`、声波目标、`lockTarget`、Boss 声波节拍与寻路仍清掉，返回后按保留状态重新锁定；阶段 1 走听觉/愤怒，阶段 2+ 走 `updateBossCombat`；额外编排无伤声波计时、冲刺状态/移动/接触与结束、入场清场冷却（见 SPEC §3.5、§5.6、§5.7） |
| `travel(Vec3d)` | 冲刺期间走自定义 `travelDash()`（固定 0.6 格/tick 追踪目标、贴地吸附、清障、接触扫掠），否则 `super.travel` |
| `setTarget` | 拒绝同类；自身已死亡/被移除时只接受清空（非空请求忽略）；目标非存活或已移除时只清空当前目标；锁定新目标瞬间在射程内补一发口水（冲刺/无伤声波状态不补枪） |
| `damage` | 结算成功后仅当自身仍存活才继续：刷新脱战计时（只统计玩家伤害）并把玩家攻击者登记为挑衅者；阶段 1 接管反击，阶段 3/4 记忆攻击者，阶段 2 只登记资格后按最近挑衅者选目标；冲刺中受击不直接结束冲刺（若既有规则换目标则按目标失效结束） |
| `shootAt` | `RangedAttackMob` 实现，`ProjectileAttackGoal` 调用；客户端/5 格内不发射；阶段 1 的 17~24 格由声波接管；冲刺或无伤声波期间不发射 |
| `tryAttack` | 用 `hush:yao_melee` + 阶段穿甲结算；总伤害读取最终 `GENERIC_ATTACK_DAMAGE`（基础 8/10 + 常驻力量 I 3 → 阶段 3/4 实际 11/13）；挥击动画与尘柱按挥击触发；命中后向上顶 0.4；冲刺或无伤声波期间直接返回 false；命中玩家后通知无伤声波状态机重置当前阶段计时 |
| `interactMob` | 拒绝喂食/驯服/上鞍等交互（返回 `PASS`）；不继承羊驼，因此没有幼年、繁殖、骑乘与箱子，旧存档里的 `Tame`/`Variant` 等标签会被忽略 |
| `getXpToDrop` | 500 |
| `getAttackAnimationProgress(float)` | 0 = 待机，0~1 = 挥击进度，按渲染端 age 插值 |
| `writeCustomDataToNbt` / `readCustomDataFromNbt` | 只存 `BossForm`、`BossFormDormant`；阶段按血量重算 |
| `forgetPlayerOnDeath(UUID)` | 公开的死亡事件入口：`retainPlayers` 移除该 UUID 的 anger/provokers/全部记忆，清 `lockTarget`/`sonicTarget`/当前目标/反击/攻击者/声波节拍/寻路；由 `Hush` 的 `AFTER_DEATH` 监听调用，不写 NBT |
| `isDashing()` / `isSonicBarrageActive()` | 只读查询：当前是否处于冲刺 / 无伤声波攻击状态；Goal 与战斗入口据此让路；均为服务端内存态 |
| `onDealtDamageToPlayer(PlayerEntity, boolean sonic)` | 包内入口：近战/口水/声波/冲刺接触实际造成伤害后调用；重置/计数 `SonicBarrage`，`sonic=true` 仅用于声波命中计数 |

#### 阶段与战斗（私有）

| 成员 | 契约 |
| --- | --- |
| `updateFormState()` | 按血量进入 Boss 形态、计算阶段、重算护甲/攻击、维护增益、触发阶段 4 事件 |
| `enterBossForm()` | 进入 Boss 形态：立即结束阶段 1 声波并清空反击（`revengeMode`/`revengeShots`/`revengeDeadline` 与攻击者），设置体型并刷新属性 |
| `combatPhaseFor(float)` | 委托 `CombatProfile.phaseFor`：非 Boss 恒为 1；Boss 形态 `r≥60%→2`、`r>30%→3`、否则 4 |
| `updateBossCombat(long)` | 阶段 2+：解析目标、按追停距离走位、按距离选择近战/口水/声波/随机档 |
| `resolveBossTarget()` | 只在当前在线、存活、非旁观的挑衅者中选目标：阶段 3/4 优先上次攻击者，其次当前/最近挑衅者；阶段 2 选当前/最近挑衅者，超 32 格返回 null；无可用挑衅者返回 null（离线/旁观资格仍保留在账本） |
| `updateBossSonic(PlayerEntity)` | 蓄力 34 tick、循环 160 tick，按阶段伤害开炮 |
| `updateMovementSpeed()` | 空闲 III；阶段 1 追逐 I；阶段 2+ 追逐 II；阶段 4 >64 格追逐 III |
| `updateBossFormRevert()` | 连续 600 tick 无目标且没有离线/旁观暂离的挑衅者才退回普通形态；`hasPendingProvoker()` 为真时暂停退回计时等待返回；退回只清愤怒/听觉记忆，不清挑衅者资格 |
| `updatePhase4Trigger(float)` | 从 >30% 跌破 ≤30% 时触发 3 分钟增益，冷却 1200 tick |
| `enterBossForm()` | 进入 Boss 形态并尝试 Boss 清场（5³，独立 900 tick 冷却）；若阶段直接为 4 再尝试阶段 4 清场（7³，独立冷却） |
| `updateFormState()` / 清场触发 | 已在 Boss 形态时检测阶段首次进入 4，尝试阶段 4 清场；冷却只由对应清场触发时重置；清场仅销毁可破坏非流体方块且 `SKIP_DROPS`，实体不受影响 |
| `travelDash()` / `clearDashObstacles(...)` | 冲刺子步追踪、`move(SELF, …)` 台阶/贴地、失败时按碰撞形状扫掠清障、扫掠盒接触任何存活非旁观玩家并以 `hush:yao_dash` 18/10 结算 |
| `DashState` 驱动字段与方法 | 暂停/恢复 `SonicBarrage` 计时、施加/清理速度 V（amp 4）与抗性提升 IV（amp 3）、打断蓄力、仅目标碰撞结束或 600 tick 超时/目标失效结束 |
| `isWatchedByPlayer()` | 非 Boss 形态下，32 格内有存活、非旁观玩家的视线夹角 ≤60° 且中间无方块碰撞箱遮挡时为 `true`；不依赖 Minecraft 几何的部分由 `GazeWatch` 计算 |
| `shouldStandStill()` | 非 Boss、**无目标**且被注视时为 `true`（战斗中不生效）；否则仅在无目标且与玩家距离 16~32 格时为 `true` |
| `meleeDamage()` / `meleePiercing()` / `spitDamage()` / `spitPiercing()` / `spitKnockback()` / `sonicDamage()` | 阶段数值档案：委托 `com.example.hush.combat.CombatProfile`（纯数值表，不依赖 Minecraft 类，由 `CombatProfileTest` 覆盖）；`meleeDamage()` 是写入属性的基础近战，实际命中另叠状态效果 |
| `chaseStopRangeSquared()` | 追停距离：8 / 16 / 16 / 32；其余距离档由 `AttackBand` / `CombatProfile` 提供 |

阶段 1 保留：`hearVibrationFrom` / `hearSupplement` / `triggerCuriosity` / `updateAngerBehavior` / `updateSonicMode` / 反击计数。
阶段 2+ 不因声音增加愤怒、好奇或声波，但 `hearVibrationFrom` / `hearSupplement` 仍把被听到的发声者记为挑衅者；玩家攻击在 `damage` 中同样标记。`nearestProvoker()` / `getEligibleProvoker()` / `isEligibleProvoker()` 负责阶段 2+ 的资格过滤；`nearestPlayer()` 只供空闲跟随/注视使用，不得用于 Boss 索敌。
`shouldRetainLedgerState(ServerWorld, UUID)`：找不到玩家（离线）或玩家仍存活（含旁观）返回 true 保留账本，只有确认死亡才返回 false；`decayAnger` 把在线、存活且非旁观谓词传给 `AngerLedger.decayIfDue`，离线/旁观期间愤怒冻结。

#### 调试接口

私有常量 `DEBUG` 默认关闭，源码读 JVM 系统属性 `hush.debug`（`Boolean.getBoolean`，需真值 `true`）。Gradle 的 `runServer` 用环境变量 `HUSH_DEBUG=1` 或项目属性 `-Phush.debug=true` 打开（两者都只认 `1`/`true`，由 `build.gradle` 注入 `hush.debug=true`）；其他运行方式在 JVM 参数加 `-Dhush.debug=true`。格式 `[Yao#<id>] <事件>`，事件含 `TRIGGER`、`SHOOT`、`SONIC enter/exit`、`SONIC barrage enter/fire/exit`、`BOSS form enter/exit`、`PHASE a -> b hp=...`（阶段变化）、`FORM`、`PHASE4 buff`、`CLEAR boss/phase4 cleared=...` 与 `skipped now=... readyAt=...`、`DASH start/clear/contact hit/end ...`、`MELEE`、`REGEN`、`PROVOKE sound vibration/attack`、`HEARING forget`、`HATE clear invalid ...`。

### 3.3 `YaoYongshouSpitEntity`

`public class YaoYongshouSpitEntity extends LlamaSpitEntity`

| 成员 | 契约 |
| --- | --- |
| `DAMAGE_TYPE` | `hush:yao_spit` |
| `setAttack(float damage, float piercing, double knockback)` | 由发射方按阶段写入 |
| `onEntityHit` | 客户端返回；同类/发射者/非生物不结算；伤害走 `YaoArmorPiercingDamageSource`；命中玩家且 `damage()` 返回 true 时通知 `YaoYongshouEntity.onDealtDamageToPlayer(player, false)` 重置无伤声波计时；击退按写入值 |
| 弹体归属 | 自有实体类型 `hush:yao_spit`（`ModEntities.YAO_SPIT`），用 `getOwner()` 判断来源；渲染复用原版 `LlamaSpitEntityRenderer` |

### 3.4 `YaoArmorPiercingDamageSource`

`public class YaoArmorPiercingDamageSource extends DamageSource`

| 成员 | 契约 |
| --- | --- |
| 构造函数 | `(RegistryEntry<DamageType>, Entity source, Entity attacker, float piercing)` |
| `getPiercing()` | 本次伤害中不参与护甲减伤的点数；由护甲 Mixin 读取 |

### 3.5 注册类

| 类 | 公开成员 | 说明 |
| --- | --- | --- |
| `ModEntities` | `YAO_YONGSHOU`、`register()` | 注册类型与默认属性 |
| `ModItems` | `YAO_YONGSHOU_SPAWN_EGG`、`register()` | 刷怪蛋 |
| `ModSounds` | 6 个 `SoundEvent`、`register()` | 音效事件 |
| `CombatProfile` | 阶段阈值、护甲、伤害/穿甲/击退、距离分段与战斗节奏（口水冷却、反击、脱战回血、变身退回、阶段 4 增益）的常量与查表方法 | 纯 Java、不依赖 Minecraft；战斗数值的单一来源，由 `CombatProfileTest` 覆盖 |
| `AngerLedger` | `anger` / `addAnger` / `setAnger`、`markProvoker` / `isProvoker` / `anyProvoker(Predicate<UUID>)`、`retainPlayers(Predicate<UUID>) -> int`、`decayIfDue(now,interval,memory)` / `decayIfDue(now,interval,memory,Predicate<UUID> active)`、`clearHearing`、`markEventHeard` / `markSupplement` / `rollbackSupplement`、`allowMinorNoise` | 纯 Java 的每玩家愤怒、挑衅者资格、配对与限频记忆。`addAnger`/`setAnger` 自动登记挑衅者；`retainPlayers` 仅移除谓词拒绝者的 anger/provokers/全部记忆并返回移除条目数（实体只对死亡玩家拒绝）；带 `active` 谓词的 `decayIfDue` 只衰减活跃玩家，离线/旁观愤怒冻结；`clearHearing` 清空愤怒与听觉/限频记忆但保留挑衅者资格；由 `AngerLedgerTest` 覆盖 |
| `GazeWatch` | `isWatching(dx, dy, dz, lx, ly, lz, distance)`、`MAX_ANGLE_DEGREES = 60`、`MAX_RANGE = 32` | 纯几何的「玩家是否注视目标」判定，不依赖 Minecraft；由 `GazeWatchTest` 覆盖 |
| `SonicCycle` | `CHARGE_TICKS = 34`、`INTERVAL_TICKS = 160`、`intervalTicks()`、`setIntervalTicks(int)`、`tick()`（返回本 tick 是否开炮）、`isIdle()`、`isCharging()`、`reset()` | 声波蓄力/间隔节拍；实体持有两个实例（Boss 阶段 / 阶段 1）；升级时循环间隔可由 160 调为 80；由 `SonicCycleTest` 覆盖 |
| `SonicBarrage` | `NO_DAMAGE_TICKS = 1200`、`ESCALATION_TICKS = 1000`、`REQUIRED_HITS = 2`、`EXECUTION_SHOTS = 3`、`activationTicks(int phase)`、`escalationTicks(int phase)`、`observe(UUID)`、`advance()`、`advance(int phase)`、`onDamageDealt(UUID, boolean sonic)`、`onSonicMiss()`、`completeExecution()`、`reset()`、`isActive()`、`isEscalated()`、`damageMultiplier()`、`isExecutionPending()`、`noDamageShots()`、`target()`、`noDamageTicks()`、`hits()` | 纯 Java 无伤声波状态机：按计时开始时的阶段取阈值，阶段 1/2/3/4 开始为 60/50/40/30 秒、升级为 50/40/30/20 秒；2 次声波实际命中退出，升级后逐次翻倍、3 次未命中标记处决；主动放弃或切换/清空目标整体清零；由 `SonicBarrageTest` 覆盖 |
| `DashState` | `STUCK_WINDOW_TICKS = 200`、`STUCK_DISPLACEMENT = 0.1`、`MAX_DASH_TICKS = 600`、`tickChase(boolean, double x, double z)`（返回是否触发）、`tickDash()`、`endDash()`、`resetStuckWindow()`、`isDashing()`、`dashTicks()` | 纯 Java 冲刺状态机：200 tick 滑动窗口位移比较、30 秒计时与结束重置；`resetStuckWindow()` 在目标切换时清空窗口但保留冲刺状态；由 `DashStateTest` 覆盖 |
| `ClearArea` | `BOSS_HALF_EXTENT = 2`、`BOSS_CENTER_ABOVE_SUPPORT = 3`、`PHASE4_HALF_EXTENT = 3`、`PHASE4_CENTER_ABOVE_SUPPORT = 4`、`region(halfExtent, centerAboveSupport)`、`BOSS_REGION`、`PHASE4_REGION`、`Offset(x, y, z)` | 纯几何：相对支撑块的 5³（125 格）/7³（343 格）偏移，dy 从 1 开始不含支撑块；由 `ClearAreaTest` 覆盖 |
| `ClearCooldown` | `TICKS = 900`、`tryBoss(long now)`、`tryPhase4(long now)`、`bossReadyAt()`、`phase4ReadyAt()` | 纯 Java 的两种独立清场冷却状态，只有对应 `try*` 成功才把该冷却设为 `now + 900`；由 `ClearCooldownTest` 覆盖 |
| `AttackBand` | `forDistance(phase, distanceSquared)` → `MELEE` / `SPIT` / `RANDOM` / `SONIC` / `CHASE_ONLY` | 距离→攻击档的查表（顺序即优先级，覆盖 `(5,16]` / `(16,24]` / `(24,64]` 等连续区间）；由 `AttackBandTest` 覆盖 |
| `TeleportSearch` | `findLandingSpot(ServerWorld, x, baseY, z)`、`isSpaceClear(ServerWorld, BlockPos)` | 传送落点搜索（3×3×4 空地判定；3×3 足迹必须全部在 `WorldBorder` 内）；只读方块，不改变实体状态 |
| `BossBarView` | `track` / `untrack` / `hide` / `clear` / `update(shouldShow, age, percent, berserk, title)` | Boss 血条：只发给追踪玩家、10 tick 节流、阶段 4 紫色「（狂暴）」；只写血条状态 |

### 3.6 村庄教室（`com.example.hush.spawn`）

`ClassroomPolicy` 是纯 Java 的村庄级判定状态机（不依赖 Minecraft，由 `ClassroomPolicyTest` 覆盖）：

| 成员 | 签名 / 值 | 契约 |
| --- | --- | --- |
| `CHANCE_PERCENT` | `80` | 每个普通平原村庄生成教室的固定概率（百分比） |
| `ROLL_BOUND` | `100` | `decide` 的随机数范围 `[0,100)`；`0..79` 命中 |
| `decide(int roll)` | `boolean` | 每个实例只采用第一次调用，重复调用保留首次结果；越界抛 `IllegalArgumentException` |
| `isUndecided()` | `boolean` | 还没掷过 |
| `shouldOffer()` | `boolean` | 命中且未建成时才为 true；每个村庄生成器据此决定是否插入教室候选 |
| `markBuilt()` | `void` | 教室已进入村庄部件列表后调用；之后不再提供。未命中时调用抛 `IllegalStateException` |
| `isBuilt()` | `boolean` | 本次村庄是否已经建成教室 |

`ClassroomStructure` 持有模板与池常量：

| 成员 | 值 / 签名 | 说明 |
| --- | --- | --- |
| `TEMPLATE_PATH` | `"classroom"` | 模板 ID 为 `hush:classroom`，文件 `data/hush/structure/classroom.nbt` |
| `PLAINS_HOUSES_POOL` | `RegistryKey<StructurePool>` = `minecraft:village/plains/houses` | 只在这个普通平原村庄主池介入；僵尸村庄与其它群系不生效 |
| `element()` | `StructurePoolElement` | 本次生成临时插入候选列表的 `legacy_single_pool_element`（`hush:classroom`，`rigid`）；按引用确认已被村庄接受，用于封顶一间 |

### 3.7 客户端

| 类 | 说明 |
| --- | --- |
| `HushClient` | 注册渲染器：`hush:yao_yongshou` 与 `hush:yao_spit` |
| `YaoYongshouRenderer` | `MobEntityRenderer`，阴影 0.5，原版僵尸贴图，`EntityModelLayers.ZOMBIE` |
| `YaoYongshouModel` | `BipedEntityModel`；待机双臂前伸，命中时三段插值抡臂 |

### 3.8 Mixin

| Mixin 类 | 目标 | 方法 | 注入点 | 作用 |
| --- | --- | --- | --- | --- |
| `PlayerSoundMixin` | `PlayerEntity` | `playSound(Lnet/minecraft/sound/SoundEvent;FF)V` | `HEAD` | 采集玩家音效，只补没有 GameEvent 的声音；潜行时该玩家的音效补充通道整体关闭 |
| `LivingEntityArmorMixin` | `LivingEntity` | `applyArmorToDamage(Lnet/minecraft/entity/damage/DamageSource;F)F` | `ModifyVariable(HEAD)` + `Inject(RETURN)` | `HEAD` 按原始伤害计算并保存有效穿甲，先从护甲计算中扣除；`RETURN` 把同一份保存值加回，不读取被护甲改写后的 `amount` |
| `VillageClassroomMixin` | `StructurePoolBasedGenerator$StructurePoolGenerator` | `generatePiece` | `Redirect`：主池 `StructurePool#getElementIndicesInRandomOrder` 调用（`ordinal = 0`） | 每个村庄只判定一次 80%；命中且未建成时把 `hush:classroom` 插到候选首位；确认进入 `children` 后封顶一间 |

配置：

```json
{
  "required": true,
  "package": "com.example.hush.mixin",
  "compatibilityLevel": "JAVA_21",
  "mixins": ["PlayerSoundMixin", "LivingEntityArmorMixin", "VillageClassroomMixin"],
  "injectors": { "defaultRequire": 1 }
}
```

Loom 1.15 在 `remapJar` 阶段重映射方法名，**不需要 refmap**。

三个 Mixin 都是 `required: true`：仅在游戏版本受支持且 Mixin 加载后注入失败时抛 `InvalidMixinException`；未验证的游戏版本由 `fabric.mod.json` 元数据先拒载。`LivingEntityArmorMixin` 是全局注入（目标是 `LivingEntity`，不只本模组实体），与其它修改护甲或包装 `DamageSource` 的模组共存时没有兼容保证。`VillageClassroomMixin` 只重定向原版 `StructurePoolGenerator` 抽取主池候选的调用，不覆盖原版房屋池 JSON；`ordinal = 0` 依赖 1.21.1 的调用顺序，升级游戏版本时要重新核对。

## 4. 资源与数据契约

### 4.1 `sounds.json`

位置 `assets/hush/sounds.json`，每个键是事件 ID 去掉命名空间后的 path：

```json
{
  "entity.yao_yongshou.spit": {
    "subtitle": "subtitles.hush.entity.yao_yongshou.spit",
    "sounds": [{ "name": "minecraft:entity.llama.spit", "type": "event" }]
  }
}
```

复用其他命名空间的事件必须写 `"type": "event"`，否则解析为空事件。

### 4.2 `damage_type`

`data/hush/damage_type/yao_spit.json`、`yao_melee.json`、`yao_dash.json` 字段模式相同（`message_id` 分别为各自名字）：

```json
{ "message_id": "yao_spit", "exhaustion": 0.1, "scaling": "never" }
```

`scaling` 必须为 `never`，否则和平难度下伤害被清零。新增伤害类型时同步：RegistryKey → 数据文件 → `lang` 的 `death.attack.<message_id>`。当前三种均为 `exhaustion: 0.1`、`scaling: never`；`yao_dash` 的 Java 常量为 `YaoYongshouEntity.DASH_DAMAGE_TYPE`。

### 4.3 语言文件

`assets/hush/lang/zh_cn.json` / `en_us.json`，键成对出现：`entity.hush.yao_yongshou`、`item.hush.yao_yongshou_spawn_egg`、`subtitles.hush.entity.yao_yongshou.*`、`death.attack.yao_spit`、`death.attack.yao_melee`、`death.attack.yao_dash`（中文「%1$s 被 %2$s 撞死了」/英文 `%1$s was rammed to death by %2$s`）。

### 4.4 模型与贴图

`assets/hush/models/item/yao_yongshou_spawn_egg.json`：

- **不能**写 `"parent": "item/generated"`（会走 `builtin/generated`，忽略自定义 `elements`）。
- 无 `parent`，内联 `display` / `gui_light`，单个元素 `from [0,0,7.5] to [16,16,7.5]`，`north`/`south` 共面。

### 4.5 村庄教室模板

位置 `data/hush/structure/classroom.nbt`，模板 ID `hush:classroom`。它是普通平原村庄房屋池的模板，不是独立的 `worldgen/structure`；完整规则见 [SPEC §12](SPEC.md#12-生成方式平原村庄教室)。

- **当前是占位**：以原版 `minecraft:village/plains/houses/plains_small_house_1`（7×7×7，DataVersion 3955）为底复制，把 `building_entrance`（`[0,0,3]`）与 `bottom`（`[3,0,3]`）两个 Jigsaw 的 `pool` 改成 `minecraft:empty`，再写入一只姚永寿实体。大占位（`plains_library_1`，11×10×17）会因占地太大常放不下，已弃用。用户之后可直接用自己导出的教室 NBT 覆盖同一路径，无需改代码。
- `entities` 固定一项：`pos = [3.5d, 1.0d, 3.5d]`、`blockPos = [3, 1, 3]`、`nbt.id = "hush:yao_yongshou"`、`nbt.CustomName = '{"text":"姚永寿"}'`、`CustomNameVisible = 1b`、`PersistenceRequired = 1b`、`Health = 100.0f`；不含 `UUID`，不使用刷怪笼。
- 模板至少保留朝街道的 `building_entrance` Jigsaw（`name = minecraft:building_entrance`、`target = minecraft:building_entrance`、`joint = aligned`、`pool = minecraft:empty`；街道一侧的 `pool = minecraft:village/plains/houses` 负责拼上它）。占位另有 `bottom` Jigsaw 且 `pool` 同样置空，所以不会顺带生成村民。
- 不提供 `data/minecraft/worldgen/template_pool/village/plains/houses.json` 覆盖；房屋池由 Mixin 在内存中按村庄加入教室。`hush:shrine` 占位已废弃，不提供别名。

## 5. 稳定度与兼容性

| 级别 | 内容 | 变更规则 |
| --- | --- | --- |
| **稳定** | 实体/物品/伤害类型/音效事件 ID、字幕键、死亡信息键、入口类名、Mixin 配置文件名 | 改名或移除属于破坏性变更，必须升 minor 并在 `changelog.d/` 片段标注 |
| **实验** | `onPlayerSound`、公开覆写方法时序、刷怪蛋模型、渲染器、阶段数值 | 可调整，需同步 SPEC/API |
| **内部** | 私有字段与常量、Goal 组合、日志文案、`DEBUG` | 可自由改动 |

- 仅支持 Minecraft 1.21.1；升级游戏版本需重新核对 `PathAwareEntity`、`RangedAttackMob`、`ProjectileAttackGoal`、`LivingEntity#applyArmorToDamage` 的签名。
- `fabric.mod.json` 的版本区间已收紧到验证范围：`minecraft: >=1.21.1 <1.21.2`，`fabric-api` 只有下界；未验证版本由元数据先拒载，`required: true` 不是版本兼容性的依据。对外不要宣称兼容 1.21.2+。
- 客户端资源是隐式依赖：僵尸贴图、`EntityModelLayers.ZOMBIE`、`minecraft:entity.llama.*` / `warden.*` 音效事件全部由原版提供，改名或改路径即失效。
- 不提供配置文件与网络包；行为由编译期常量决定。

## 6. 扩展指南

### 6.1 新增音效事件

1. `ModSounds` 增加 `register("entity.yao_yongshou.<name>")`。
2. `assets/hush/sounds.json` 增加条目，`sounds[].type` 写 `event`。
3. 两个 `lang` 文件增加字幕键。
4. 同步 SPEC §7。

### 6.2 调整阶段数值

常量与阶段档案都在 `YaoYongshouEntity` 顶部/阶段方法中，改完后：

1. 更新 [SPEC §6 数值总表](SPEC.md#6-数值总表)。
2. 按 [SPEC §10 验收用例](SPEC.md#10-验收用例) 回归。
3. 在 `changelog.d/` 记录片段。

### 6.3 部分穿甲

只传 `YaoArmorPiercingDamageSource`，不要拆成两次 `damage()`：同一 tick 的第二次伤害会触发无敌帧而被吞掉。有效穿甲由纯逻辑 `ArmorPiercing.effective/armorSubject/restore` 计算，必须用护甲结算前的原始总伤害封顶，并在 `RETURN` 加回同一份值。

### 6.4 替换教室模板

1. 在游戏里制作教室，在朝街入口放置一个 `minecraft:jigsaw` 方块：`name` 与 `target` 均为 `minecraft:building_entrance`，`pool` 为 `minecraft:empty`（只需被街道一侧拼接，不再向外接子部件；占位模板即如此），`joint` 为 `aligned`；不要保留刷怪笼。
2. 把要生成的姚永寿放进教室，用命名牌或命令设为「姚永寿」，确保 `PersistenceRequired:1b`、不写 `UUID`。
3. 用结构方块保存为模板 `hush:classroom`，覆盖 `src/main/resources/data/hush/structure/classroom.nbt`（或资源包里同路径的同名文件）。
4. 无需改 Java 或任何 JSON；新建普通平原村庄重新生成即可。已有存档里已生成的村庄不会补发。

## 7. 日志与排障

| 现象 | 排查点 |
| --- | --- |
| 字幕显示键名 | `sounds.json` 的 `subtitle` 与 `lang` 键不一致 |
| `Unable to play empty soundEvent` | 少了 `"type": "event"` |
| 启动报 `InvalidMixinException` | 目标方法签名变化或 `hush.mixins.json` 未更新 |
| 护甲穿透无效 | `LivingEntityArmorMixin` 是否注入；伤害源是否为 `YaoArmorPiercingDamageSource` |
| 和平难度无伤害 | 伤害类型是否 `scaling: never`；声波是否用了 `minecraft:sonic_boom` |
| 刷怪蛋有厚度/重影 | 模型是否误加 `item/generated` parent |
| 阶段不变化 | `updateFormState` 是否每 tick 执行；最大生命是否被其他模组覆盖（基值应为 100） |
| 教室不出现或出现多间 | 启动日志是否有 `InvalidMixinException`；`VillageClassroomMixin` 的目标是否为 `StructurePoolBasedGenerator$StructurePoolGenerator#generatePiece`；是否只走了普通平原村庄 `houses` 主池；单测 `ClassroomPolicyTest` 是否通过 |
| 想看教室判定过程 | 打开调试开关后看 `[Classroom] village roll=<0..99> -> generate/skip`、`offering classroom as first candidate`、`classroom accepted; no more offers for this village`（`runServer` 用 `HUSH_DEBUG=1` 或 `-Phush.debug=true`，其他运行方式加 JVM 参数 `-Dhush.debug=true`）；同一村庄的 `accepted` 至多一次 |
| 教室有房子但没有姚永寿 | `data/hush/structure/classroom.nbt` 的 `entities` 是否含 `hush:yao_yongshou` 与 `CustomName`；`/place template hush:classroom` 手工验证 |
