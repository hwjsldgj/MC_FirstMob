# 红线与踩坑

本文件记录 `docs/SPEC.md` 背后的原因和踩过的坑，按主题给稳定编号。行为口径仍以 [SPEC](SPEC.md) 为准。

## 1. 目标与索敌

- **P1-01** `targetSelector` 始终为空；反击只由 `damage()` 计数，不靠 `RevengeGoal`/`SpitRevengeGoal`。不要把基类改回羊驼或加回反击 Goal，否则清空目标后会被重新锁回。
- **P1-02** 同类永不被 `setTarget` 接受，口水永不伤害同类。
- **P1-03** 未攻击过它、也没发出被它听到声音的玩家不得成为目标：阶段 1 只由愤怒/受击产生目标；阶段 2+ 只能从挑衅者中选，不得回退到任意 `nearestPlayer()`。
- **P1-04** `nearestPlayer()` 只供空闲跟随/注视，Boss 索敌用 `nearestProvoker`/`getEligibleProvoker`。
- **P1-05** 阶段 2 超过 32 格脱锁；阶段 3/4 永不因距离脱锁；没有可用挑衅者时不立即索敌。
- **P1-06** `CloseMeleeGoal` 必须在 `canStart` 与 `shouldContinue` 都限制 5 格，否则会抢口水的目标。
- **P1-07** 目标死亡/移除时只允许清空，不允许换目标；自身死亡/移除时只接受清空请求。
- **P1-08** 反击计数只在真正发射口水或近战命中时扣减。
- **P1-09** 没有幼年、繁殖、骑乘与箱子：`isBaby()` 恒 false，`interactMob` 返回 `PASS`。

## 2. 攻击、伤害与穿甲

- **P2-01** 阶段 1 的远程手段只由愤怒决定：警觉吐口水；100 愤怒只在 17~24 格放声波；6~16 格仍吐口水。
- **P2-02** 所有阶段 ≤5 格不生成口水；声波蓄力开始后先打完这一发，除非按规则退出声波、目标失效或冲刺打断。
- **P2-03** 阶段 4 的 >16~24 格随机档：75% 口水 8 点、25% 声波 12 点，均带击退。
- **P2-04** 和平难度不清零伤害：口水/近战用自定义伤害类型（`yao_spit`/`yao_melee`，`scaling: never`）；声波用 `minecraft:sonic_boom`。
- **P2-05** 部分穿甲不能拆两次 `damage()`（同一 tick 第二次会走无敌帧）。用 `YaoArmorPiercingDamageSource` + `LivingEntityArmorMixin`：在 `applyArmorToDamage` 的 `HEAD` 按原始伤害计算并保存有效穿甲，先减穿甲，`RETURN` 原样加回；不能拿 `RETURN` 里被护甲归约后的 `amount` 再封顶。反例：冲刺 18 点中 10 穿甲，旧实现只掉 16 点；现为 8 点过护甲 + 10 点加回（无甲 18；全套下界合金 12.112）。
- **P2-06** 穿甲值按本次原始伤害封顶；负值/非有限值按 0 处理，避免变成加血。有效穿甲确定后不得被归约值再次封顶。
- **P2-07** 击退方向：`takeKnockback(strength, x, z)` 内部会取反，要传「从目标指向攻击者」的向量。声波击退用声波起点指向目标眼部的归一化方向，冲量 `(direction.x × 2.5 × (1 - 抗性), direction.y × 0.5 × (1 - 抗性), direction.z × 2.5 × (1 - 抗性))`；水平合量可小于 2.5×，竖直可向下。
- **P2-08** 致命伤后不再锁定、吐口水或开炮；死亡动画期间 `tick()` 不推进战斗。阶段 1 目标死亡/移除时立即清目标、反击与还手计数。
- **P2-09** 首次锁定的补枪只在真正发射口水后写冷却；`shootAt` 要区分“尝试”和“发射”。
- **P2-10** 击杀经验固定 500（`getXpToDrop`），非 Boss 形态也一样。

## 3. 阶段、属性与增益

- **P3-01** 属性表自己补：移动 0.175、跟随 40、台阶 1、安全摔落 6、摔伤倍率 0.5；`MobEntity` 默认没有 `GENERIC_ATTACK_DAMAGE`，必须补基值 5。
- **P3-02** 护甲每 tick 按阶段重算 5/10/15/20，韧性 0；攻击力基值 5/8/8/10。
- **P3-03** 阶段 3/4 的力量 I 必须进入近战：读最终 `GENERIC_ATTACK_DAMAGE`（实际 11/13），不能直接用基础表。
- **P3-04** 阶段重算比较 `getBaseValue()`，不能比较被力量修饰后的最终值，否则每 tick 误判并刷日志。
- **P3-05** `ensureInfiniteEffect` 必须返回 `addStatusEffect` 的真实结果。
- **P3-06** 阶段 4 额外增益由“跌破 30%”事件触发，冷却 1200 tick，可重复；不要每 tick 续。
- **P3-07** 回血跨阈值只降阶段、撤增益，不退出 Boss；退出只在连续 600 tick 无目标且无离线/旁观挑衅者时发生；退回后血量仍 <80% 需重新获得目标才再变身。
- **P3-08** 脱战回血：200 tick 未受玩家伤害且未满血时挂无限生命恢复 I；非玩家伤害不重置；满血/被玩家打中立即移除。阶段 4 添加限时再生 II 前先收回自有无限再生 I，否则原版会把无限 I 藏进 `hiddenEffect`。
- **P3-09** 进入 Boss 形态必须立即结束阶段 1 声波、清空反击与攻击者，不能把旧蓄力或还手计数带进 Boss。

## 4. 听觉、愤怒与挑衅者

- **P4-01** 单一愤怒入口：振动为主，音效只补没有 GameEvent 的声音（2 tick 配对）；同一声音不能重复计愤怒。
- **P4-02** 振动有距离延迟；补充音效要能回滚：同 tick 标记，官方事件到达时撤销补充值并收回误触发的索敌/声波副作用。潜行时该玩家的音效补充整体关闭；振动主通道不受影响。
- **P4-03** `Vibrations` 每服务端 tick 推进 `Vibrations.Ticker.tick`，并通过 `updateEventHandler` 交给实体的 `EntityGameEventHandler`。
- **P4-04** 愤怒 0~100，每 20 tick -1；<30 冷静 / 30~99 警觉 / 100 激怒；声波 100 进入、<90 退出。
- **P4-05** 好奇只在阶段 1 冷静且无目标时触发：看声源 40 tick、冷却 40 tick；有目标/声波/Boss 立即停止。
- **P4-06** 挑衅者资格不随愤怒衰减；离线、旁观、退出 Boss 都保留，只随玩家死亡或服务器关闭清空；`clearHearing()` 不得清 `provokers`；愤怒与资格不写 NBT。
- **P4-07** 离线/旁观期间愤怒衰减要冻结：`AngerLedger.decayIfDue(..., active)` 只对活跃玩家生效。
- **P4-08** 离线/旁观只清实体级引用，不清账本：账本保留谓词是 `player == null || player.isAlive()`；清当前目标、反击、攻击者、`sonicTarget`、`lockTarget`、声波节拍与寻路。
- **P4-09** 死亡必须即时清除：Fabric `AFTER_DEATH` 调所有已加载姚永寿的 `forgetPlayerOnDeath(uuid)`，清资格/愤怒/记忆/目标/硬锁；Carpet 假玩家的 `/kill` 不触发玩家 `onDeath`，可模拟纯离线；真实死亡可用 `/damage ... minecraft:generic_kill`。
- **P4-10** 存在离线/旁观挑衅者时 `hasPendingProvoker()` 让 Boss 暂停退回计时等待返回；Boss 听声只登记挑衅者，不加愤怒/好奇。
- **P4-11** 振动回调不能因 Boss 形态拒绝，音效补充也不能跳过 Boss，否则发出的声音进不了 Boss 可锁定集合。

## 5. 注视、跟随与传送

- **P5-01** 注视遮挡按方块碰撞箱：每 5 tick 用 `RaycastContext.ShapeType.COLLIDER` 采样；玻璃、树叶等有碰撞箱也会挡；不要每 tick 采样。
- **P5-02** 注视验收需要超平坦世界（`level-type=minecraft:flat`），否则射线被地形挡住。
- **P5-03** 空闲传送偏角 35°~145°（左右随机，不要正前方），半径 18~22，落点需 3×3×4 空地；找不到退到 48~64 格，5 秒（100 tick）后重试。
- **P5-04** 3×3 足迹必须完整落在世界边界内；近点和 fallback 都无解时留在原位，100 tick 后重试。

## 6. 表现、资源与版本

- **P6-01** 音效事件用 `{"type":"event"}` 转发原版事件，不要写死 sound id。
- **P6-02** 刷怪蛋模型不能写 `"parent": "item/generated"`，否则忽略 `elements`。
- **P6-03** 渲染取模型部件用 `context.getPart(EntityModelLayers.ZOMBIE)`，不是 `bakeLayer`。
- **P6-04** 攻击动画用 `ATTACK_START_AGE = age`，渲染按 `age + tickDelta` 插值；不要用会被原版覆盖的 `handSwingProgress`。
- **P6-05** Mixin 由 Loom 的 `remapJar` 重映射，不需要手写 refmap。
- **P6-06** `fabric.mod.json` 版本区间保持 `>=1.21.1 <1.21.2`；Mixin 配置 `required: true`。`required: true` 只在受支持版本注入失败时抛 `InvalidMixinException`，不是版本拒载手段。
- **P6-07** 旧存档的羊驼遗留标签（`Tame`、`ChestedHorse`、`Variant`、`Strength`、`Age`）会被忽略；实体可继续用，血量仍 100。

## 7. 村庄教室

- **P7-01** `VillageClassroomMixin` 重定向主池 `getElementIndicesInRandomOrder`（`ordinal = 0`）；每村只掷一次 `nextInt(100)`，命中后把教室插到候选首位，原版候选顺序不变。
- **P7-02** 每村最多一间：只有确认教室实例进入 `children` 后才 `markBuilt()`；不要在命中时立刻标记（可能放不下）。
- **P7-03** 不要覆盖原版 `houses.json` 或向其中追加教室；注入失败要自然落回普通候选。
- **P7-04** 模板保持小体积：当前用 `plains_small_house_1`（7×7×7），两个 Jigsaw 连接块 pool 为 `minecraft:empty`，室内 `(3.5, 1.0, 3.5)` 放姚永寿；不要改回大模板。
- **P7-05** 教室 NBT 保留 `id`、`CustomName`、`PersistenceRequired`；不要写 `UUID`，不要用刷怪笼；替换 `classroom.nbt` 即可换内容。

## 8. 无伤声波、清场与冲刺

- **P8-01** 无伤声波开始阈值按**计时开始时**阶段：阶段 1/2/3/4 为 60/50/40/30 秒。只有对当前目标经 `damage()` 返回 true 的实际伤害才重置；创造/免疫/无敌帧不算。主动放弃已锁定玩家（阶段 1 超出 24 格、愤怒回落收手、反击超时/打完、阶段 1 声波超出 24 格）必须立即清空目标与计时/状态，不得触发；目标死亡/离线/旁观/切维度/不再当前目标也清零。全部内存态，不写 NBT。
- **P8-02** 无伤声波只放声波、原地站定；实际命中 2 次退出。激活后按**激活时阶段**的升级阈值（阶段 1/2/3/4 为 50/40/30/20 秒）进入升级：伤害逐次 ×2（无上限）、循环间隔 160→80 只减半一次；升级后连续 3 次未命中播“姚永寿：愤怒”占位音效（原版监守者咆哮），下一次冷却结束用 `hush:yao_judgment` 处决锁定玩家（含创造模式；旁观不是有效目标），死亡提示“XX 被姚永寿制裁了”。任意实际伤害或目标变化清空升级/处决状态。冲刺期间暂停 `advance()` 且不得进入；无伤声波不算追击。
- **P8-03** 入场清场只在 `enterBossForm()`（5³）与 Boss 形态首次进入阶段 4（7³）触发；阶段 1 愤怒 100 不清。两种清场独立 900 tick 冷却，只由对应触发重置；不要与阶段 4 增益 1200 tick 冷却混用；低血量直接进 Boss 先 5³ 后 7³；回血后再进阶段 4，冷却过了可再清。
- **P8-04** 清场中心相对支撑块 S：5³ 中心 `S+(0,3,0)`、dy=1..5、dx/dz=±2；7³ 中心 `S+(0,4,0)`、dy=1..7、dx/dz=±3；都不含支撑块。不要用实体坐标 `BlockPos.ofFloored(x,y,z)` 当基准（会偏一格）。
- **P8-05** 清场只把硬度 ≥0、非空气、不含流体的方块写空气；不可破坏方块（硬度 <0）、水/岩浆/含水方块保留，实体不受影响，容器内容物也不掉落。带方块实体的方块先 `world.removeBlockEntity(pos)` 再 `setBlockState(..., Block.NOTIFY_ALL | Block.SKIP_DROPS)`；只写 `SKIP_DROPS` 时箱子仍可能散落内容物。
- **P8-06** 冲刺触发只认“当前目标是在线存活非旁观玩家且主动追击”：非 Boss 距离 >5 格，Boss 距离 >追停距离；无伤声波站定不算追击。`DashState` 用 200 tick 窗口比较当前与 200 tick 前水平位置，位移 <0.1 才触发；任一 tick 不追击或目标 UUID 变化清空窗口，冲刺结束也清空。
- **P8-07** 冲刺增益：速度 V（amplifier 4）、抗性提升 IV（amplifier 3），无限时长到结束；结束立即移除冲刺抗性并恢复 Boss 常驻抗性 I / 正常速度等级。读档不能残留冲刺增益；这些状态不写 NBT。
- **P8-08** 冲刺禁用一切攻击：`CloseMeleeGoal`/`LockAwareProjectileAttackGoal`/`IdleWanderGoal` 不启动不继续，`tryAttack`/`tryShootAt`/`fireSonicBoom`/`setTarget` 补枪与常规战斗决策让路；开始时打断蓄力且不发射。接触伤害例外。
- **P8-09** 冲刺接触用本 tick 实际移动扫掠碰撞箱（外扩 0.05）对所有存活非旁观玩家；每人每次相交单次 `player.damage(new YaoArmorPiercingDamageSource(yao_dash, this, this, 10), 18)`，由 Mixin 拆 10 穿甲/8 常规，不能拆两次 `damage()`；无冲刺专属冷却，靠原版无敌帧。只有 `damage()` 返回 true 才重置无伤声波计时；目标接触结束冲刺。
- **P8-10** 冲刺用 `travel()` 覆盖：固定 0.6 格/tick、6 子步追踪目标、向下贴地吸附 0.75 格/tick、`move(SELF, …)` 走原版台阶（step_height=1）与碰撞；清障只在正常移动被挡时对扫掠盒相交的碰撞形状生效（实现允许双向小幅扩张），只清可破坏非流体方块并 `SKIP_DROPS`；不得清脚下/支撑地面、可走台阶或坡面、基岩/屏障/流体或穿墙；被完全挡住就等 600 tick 超时。
