# 红线与踩坑（全量）

本文件是 [SPEC §9 不变量](SPEC.md#9-不变量) 的展开版：逐条记录「约束 + 原因 + 踩过的坑」，按主题分组并给稳定 ID。入口索引在 [AGENTS §5](../AGENTS.md#5-硬约束索引)；改代码前至少过一遍与本次改动相关的分组，行为口径仍以 SPEC §9 与各章为准。

条目 ID 形如 `P3-02`（`P` + 分组号 + 组内序号），稳定不变，代码注释、PR 正文与 `CHANGELOG` 直接引用该 ID；新增条目追加在所属分组末尾，不重排既有编号。

## 1. 目标与索敌

- **P1-01** `targetSelector` 始终为空；反击只由 `damage()` 计数，不靠 `RevengeGoal`。旧基类 `LlamaEntity` 的 `targetSelector` 自带 `SpitRevengeGoal`，会在清空目标后立刻锁回上次攻击者；现在基类是 `PathAwareEntity`，`initGoals` 仍先 `goalSelector.clear()` / `targetSelector.clear()` 再重建。不要改回继承羊驼，也不要加回 `RevengeGoal` / `SpitRevengeGoal`。
- **P1-02** 同类永不被 `setTarget` 接受，口水永不伤害同类。
- **P1-03** 未攻击过它、也没发出被它听到声音的玩家不得被索敌：阶段 1 只由愤怒/受击反击产生目标；阶段 2+ 的 `resolveBossTarget` 只能从 `ledger.isProvoker(uuid)` 的玩家中选，不得回退到任意 `nearestPlayer()`。
- **P1-04** `nearestPlayer()` 仍服务于空闲跟随与注视，不能直接改它的含义；Boss 索敌用 `nearestProvoker` / `getEligibleProvoker` / `isEligibleProvoker`。
- **P1-05** 阶段 2+ 只在挑衅者中索敌：阶段 2 超 32 格脱锁，阶段 3/4 永不因距离脱锁，无可用挑衅者时不立即索敌。
- **P1-06** 近战抢目标：`CloseMeleeGoal` 必须在 `canStart` 与 `shouldContinue` 两处都卡 5 格，否则会在 6~16 格区间抢走口水的目标。
- **P1-07** `setTarget` 的存活口径：目标已死亡/已移除时只允许清空当前目标，不允许换成别人；自身已死亡/被移除时只接受清空，任何非空目标请求都被忽略，避免尸体被 Goal/伤害路径重新锁定。
- **P1-08** 反击计数只在 `shootAt` / `tryAttack` 真正命中时扣减。
- **P1-09** 没有幼年、繁殖、骑乘与箱子：`isBaby()` 恒 false，`interactMob` 返回 `PASS`；新基类没有羊驼的繁殖/幼年接口，不要覆写或加回来（刷怪蛋只用 `spawnEgg` 流程，不生成幼体）。

## 2. 攻击档位、伤害与穿甲

- **P2-01** 阶段 1 的远程手段只由愤怒档位决定：警觉吐口水，100 激怒只在 17~24 格放声波；6~16 格仍吐口水。
- **P2-02** 近战距离内不生成口水（所有阶段 ≤5 格）；声波蓄力开始后必须先打完这一发，不能被新一轮决策打断。
- **P2-03** 阶段 4 的 >16~24 格随机档：75% 口水 8 点、25% 声波 12 点，均带击退。
- **P2-04** 和平难度不清零伤害：`PlayerEntity.damage` 会把 `isScaledWithDifficulty()` 的伤害清零，所以口水和近战都用自定义伤害类型（`yao_spit` / `yao_melee`），`"scaling": "never"`；声波继续用 `minecraft:sonic_boom`。
- **P2-05** 部分穿甲不能拆两次伤害：同一 tick 第二次 `damage()` 会走无敌帧被吞。用 `YaoArmorPiercingDamageSource` + `LivingEntityArmorMixin`，在 `applyArmorToDamage` 的 `HEAD` 按原始总伤害计算并保存有效穿甲，先减穿甲值、`RETURN` 时把同一份保存值加回；不能读取 `RETURN` 回调里的 `amount`（它已是被原版护甲归约后的结果）。
- **P2-06** 穿甲值按本次原始伤害封顶；负值或非有限值要有兜底，避免变成加血。有效穿甲在护甲归约前确定后不得被归约值再次封顶，否则无甲阶段 3 口水 5 点也会只结算 4 点。
- **P2-07** 击退方向：`LivingEntity.takeKnockback(strength, x, z)` 内部会取反，要传「从目标指向攻击者」的向量。声波击退沿用原版系数口径：取从声波起点指向目标眼部的归一化三维方向 `direction`，冲量为 `(direction.x × 2.5 × (1 - 击退抗性), direction.y × 0.5 × (1 - 击退抗性), direction.z × 2.5 × (1 - 击退抗性))`；水平合量可小于 `2.5 × (1 - 抗性)`，竖直分量可向下，**不是**固定向上 0.5。
- **P2-08** 致命伤后不再锁定或吐口水，死亡动画期间也不得推进战斗：`damage()` 在 `super.damage()` 之后检查 `isAlive()`，已死就只做清理；实体 `tick()` 在 `!isAlive()` 时提前返回，阶段 1 声波不再蓄力/开炮，`updateBossCombat` 同样先判存活。阶段 1 目标死亡/移除时立即清目标、反击与还手计数。
- **P2-09** 首次锁定只在真正发射口水后写冷却；`shootAt` 要返回「是否发射」，不能按「尝试过」算。
- **P2-10** 击杀经验固定 **500 点**（`getXpToDrop` 返回 `BOSS_XP_REWARD`），非 Boss 形态也一样；要改先改 SPEC 与 README。

## 3. 阶段、属性与增益

- **P3-01** 属性表自己补：`movement_speed` 0.175、`follow_range` 40、`step_height` 1、`safe_fall_distance` 6、`fall_damage_multiplier` 0.5；`MobEntity` 默认没有 `GENERIC_ATTACK_DAMAGE`，`ModEntities` 里必须补基值 5，近战才不会崩。
- **P3-02** 阶段护甲每 tick 按档重算：5 / 10 / 15 / 20，韧性 0；`GENERIC_ATTACK_DAMAGE` 基值 5 / 8 / 8 / 10。
- **P3-03** 力量 I 必须进近战：阶段 3/4 的 `tryAttack` 读最终 `GENERIC_ATTACK_DAMAGE`（含力量 I 的 +3，即 11 / 13），不能直接用 `CombatProfile.meleeDamage()`，否则面板显示 11/13、实际仍打 8/10。
- **P3-04** 阶段属性重算必须比较 `getBaseValue()`，不能比较被力量修饰的最终值，否则每 tick 都误判「需要重算」并把 `FORM` 日志刷爆。
- **P3-05** `ensureInfiniteEffect` 必须返回 `addStatusEffect` 的真实结果，不能假定一定成功（已有同效果时不会再添加）。
- **P3-06** 阶段 4 的额外增益由「跌破 30%」的事件触发，冷却 **1200 tick**，可重复触发；不要每 tick 无条件续。
- **P3-07** 回血跨阈值只降阶段、撤增益，不退出 Boss 形态；退出只在连续 **600 tick** 无目标、且没有可返回的挑衅者时发生；退回后血量仍 <80% 需重新获得目标才再变身（`bossFormDormant`）。
- **P3-08** 脱战回血：200 tick **未受到玩家伤害**且未满血时挂无限生命恢复 I；非玩家伤害不重置计时；满血或被玩家打中立即移除（只移除本机制挂上的无限恢复 I，不动阶段 4 增益等其他恢复效果）。阶段 4 加限时再生 II 前必须先收回自有无限再生 I；否则原版升级会把无限 I 藏入 `hiddenEffect`，清标志后它会在 180 秒到期时重新出现并永久回血。
- **P3-09** 进入 Boss 形态（`enterBossForm`）必须立即 `stopSonicMode()` 并清空反击（`revengeMode`、`revengeShots`、`revengeDeadline` 与 `attacker`），不能把阶段 1 的声波蓄力或还手计数带进 Boss 形态。

## 4. 听觉、愤怒与挑衅者

- **P4-01** 单一愤怒入口：振动为主，音效只补「没有对应 GameEvent」的声音（2 tick 配对）。不要给同一事件既发振动又单独加愤怒，否则翻倍。
- **P4-02** 振动事件不在同一 tick 到达，且带距离延迟；补充音效要能回滚：同 tick 先按 `accepts` 标记，`undoSupplementIfAny` 在官方事件到达时撤销补充值，并同步收回这次补充误触发的索敌/声波副作用（重算阶段 1 行为），再由官方事件按自身分类处理。潜行时该玩家的音效补充通道**整体关闭**（`dispatchSupplement` 对 `bypassesSteppingEffects` 直接返回，不区分声音种类）；振动主通道不受影响，其中潜行脚步声仍被原版振动忽略。
- **P4-03** `Vibrations` 每 tick 要推进 `Vibrations.Ticker.tick`，并把 `updateEventHandler` 交给实体的 `EntityGameEventHandler`，否则振动永远收不到。
- **P4-04** 愤怒 0~100，每 20 tick 减 1：<30 冷静 / 30~99 警觉 / 100 激怒；声波在 100 进入、<90 退出，避免边界抖动。
- **P4-05** 好奇只属于阶段 1 的冷静无目标状态：看声源 40 tick、冷却 40 tick；有目标、放声波或进 Boss 立即停止。
- **P4-06** 挑衅者资格不随愤怒衰减：离线、旁观、退出 Boss（`clearHearing()`）都保留，只随玩家死亡（`AFTER_DEATH` → `forgetPlayerOnDeath`）或服务器关闭清空；区块卸载/重载（实体从内存移除）后资格与愤怒同样丢失，需重新挑衅；`clearHearing()` 只清愤怒/听觉/限频记忆，**不得**清 `provokers`；愤怒与资格都不写 NBT。
- **P4-07** 离线/旁观期间愤怒衰减要冻结：`AngerLedger.decayIfDue(..., active)` 只对非旁观、在线的玩家生效，返回后继续。
- **P4-08** 离线/旁观只清实体级引用，不清账本：`forgetInvalidPlayers` 的账本谓词是 `player == null || player.isAlive()`；对失效玩家要清当前目标、反击状态、`getAttacker()`（失效玩家作为攻击者时立即 `setAttacker(null)`，即使没有当前目标）、`sonicTarget`、阶段 3/4 `lockTarget`、Boss 声波节拍与寻路。返回后阶段 1 从冻结的愤怒继续，Boss 凭保留的挑衅者资格重新锁定。不要把离线/旁观玩家当成「应清除」传给 `retainPlayers`。
- **P4-09** 死亡必须即时清除：Fabric `ServerLivingEntityEvents.AFTER_DEATH` 调用所有已加载姚永寿的 `forgetPlayerOnDeath(uuid)`，清资格/愤怒/记忆/目标/硬锁，覆盖「死亡后立刻断开」；Carpet 假玩家的 `/kill` 不触发玩家 `onDeath`，可用来模拟纯离线；真实死亡用 `/damage ... minecraft:generic_kill`（日志 `HEARING forget`）。验收用 A17/A24/A33/A34/A38/A39。
- **P4-10** Boss 阶段存在离线/旁观挑衅者时，`hasPendingProvoker()` 让 `updateBossFormRevert` 暂停退回计时等待返回；Boss 听声只 `markProvoker`，不加愤怒/好奇，也不放声波。
- **P4-11** `YaoVibrationCallback.accepts` 不能因 `bossForm` 直接拒绝，`dispatchSupplement` 也不能跳过 Boss，否则「发出声音」的玩家永远进不了 Boss 的可锁定集合。验收用 A34–A36、A38、A39 与本地 R4/R5 回归。

## 5. 注视、跟随与传送

- **P5-01** 注视遮挡按方块碰撞箱：每 **5 tick** 用 `RaycastContext.ShapeType.COLLIDER` 采样，隔墙不算，但玻璃、树叶这类有碰撞箱的方块也会挡住；不要改成只看距离与夹角，也不要改成每 tick 采样。
- **P5-02** 注视验收依赖超平坦世界（`level-type=minecraft:flat`），否则射线被地形挡住、`GAZE` 分支不触发。
- **P5-03** 空闲传送：偏角 35°~145°（左右随机，**不要出现正前方**），半径 18~22，落点需 3×3×4 空地；找不到就退到 48~64 格再试，5 秒（100 tick）后重试。
- **P5-04** 3×3 足迹必须完整落在 `WorldBorder` 内；越界直接跳过该候选。近点与 fallback 都无解时留在原位，100 tick 后重试。

## 6. 表现、资源与版本元数据

- **P6-01** 音效事件必须用 `{"type": "event"}` 转发原版事件，不能写死 sound id。
- **P6-02** 刷怪蛋模型不能写 `"parent": "item/generated"`，否则按 alpha 生成挤压壳、忽略 `elements`。
- **P6-03** 渲染取模型部件用 `context.getPart(EntityModelLayers.ZOMBIE)`，不是 `bakeLayer`。
- **P6-04** 攻击动画用 `ATTACK_START_AGE = age`，渲染侧按 `age + tickDelta` 插值；不要用 `handSwingProgress`（会被原版挥臂覆盖）。
- **P6-05** Mixin 由 Loom 1.15 的 `remapJar` 重映射，不需要手写 refmap；手写 refmap 会直接报错。
- **P6-06** `fabric.mod.json` 版本区间保持 `>=1.21.1 <1.21.2`，`mixin` 配置 `required: true`、描述符用字符串；未验证的版本由元数据先拒载。`required: true` 仅在游戏版本受支持且 Mixin 加载后注入失败时才抛 `InvalidMixinException`，不要把它说成版本不兼容的拒载手段。
- **P6-07** 旧存档兼容：羊驼遗留的 `Tame` / `ChestedHorse` / `Variant` / `Strength` / `Age` 等标签会被忽略，实体本身可继续用；冒烟断言「不崩且血量 100」必须保持。

## 7. 村庄教室生成

- **P7-01** `VillageClassroomMixin` 重定向 `StructurePoolGenerator#generatePiece` 中主池 `getElementIndicesInRandomOrder`（`ordinal = 0`）；每个村庄只掷一次 `nextInt(100)`（`CHANCE_PERCENT = 80`、`ROLL_BOUND = 100`），命中就把教室候选插到首位，原版候选保持原洗牌顺序跟在后面。
- **P7-02** 每村最多一间：只有确认本次注入的教室实例出现在 `children` 后才 `markBuilt()`；一旦建成 `shouldOffer()` 永远为 false；每次候选列表最多插一次。不要在「命中」时立刻标记（可能放不下而白占名额）。
- **P7-03** 不要覆盖 `houses.json` 之类的原版池文件，也不要在 `json` 里追加教室元素；注入失败要自然落回普通候选。
- **P7-04** 模板保持小体积：当前用 `plains_small_house_1`（7×7×7），两个 Jigsaw 连接块的 pool 都是 `minecraft:empty`，室内 `(3.5, 1.0, 3.5)` 放姚永寿。不要改回 `plains_library_1`（实测 74 个村庄只有 21 间成功落下）。
- **P7-05** 教室 NBT 必须保留 `id`、`CustomName`、`PersistenceRequired`；不要写 `UUID`，不要用刷怪笼。用户替换 `data/hush/structure/classroom.nbt` 即可换内容，不要改代码里的模板 ID。
