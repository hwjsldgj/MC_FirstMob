# 行为规范（SPEC）

> 本文是姚永寿行为的**唯一事实来源**：代码常量、README 的描述与本文不一致时，先确认哪边是当前设计，再让两边一致。
> 注册 ID、Java 接口与资源契约见 [API.md](API.md)；面向玩家的简介见 [README](../README.md)；工程约定见 [AGENTS](../AGENTS.md)。

## 1. 术语

| 术语 | 含义 |
| --- | --- |
| 阶段 | 1~4，按当前血量比例取档；Boss 形态下限为 2 |
| 真噪音 | 玩家发出的、被听觉接收的声音；大噪音 +12，脚步/落地/受击 +5（每类 5 秒最多 1 次） |
| 愤怒 | 仅阶段 1 使用；每玩家 0~100，每 20 tick -1；30 警觉、100 激怒 |
| 好奇 | 阶段 1 冷静时听到声音后转向声源 40 tick |
| 挑衅者 | 曾攻击姚永寿或发出被它听到声音的玩家；Boss 阶段只从挑衅者中索敌，资格不随愤怒衰减，离线/死亡/旁观或退回普通形态时清除 |
| 硬锁 | 阶段 2+ 不因声音积累愤怒，只在挑衅者中锁定当前/最近目标 |
| 穿甲 | 指定点数的伤害不参与护甲减伤，抗性/保护照常结算 |

1 tick = 1/20 秒。

## 2. 实体基线

| 项 | 值 |
| --- | --- |
| 实体 ID | `hush:yao_yongshou` |
| Java 基类 | `PathAwareEntity`（不继承羊驼；寻路 + `RangedAttackMob` 吐口水） |
| 外形 | 僵尸 `BipedEntityModel`（`EntityModelLayers.ZOMBIE`）+ 原版僵尸贴图；待机双臂前伸 |
| 碰撞箱 | 宽 0.6 × 高 1.95，眼高 1.62；`GENERIC_SCALE = 2` 后实际 1.2 × 3.9 |
| 生成组 / 追踪范围 | `SpawnGroup.MISC` / 10 |
| 属性 | `max_health = 100` + `movement_speed = 0.175` + `follow_range = 40` + `step_height = 1` + `safe_fall_distance = 6` + `fall_damage_multiplier = 0.5` + `scale = 1` + `armor = 5` + `armor_toughness = 0` + `attack_damage = 5` + `attack_knockback = 0`；移动/跟随/陡坡/摔伤与原版羊驼一致 |
| 血量 | 100 点；生成时满血 |
| 形态 | 普通（阶段 1）⇄ Boss（阶段 2~4）；Boss 形态 `scale = 2`、显示 Boss 血条 |
| 常驻 | `setPersistent()`：只能被打死或指令移除 |
| 掉落经验 | 500 点 |
| 幼年 / 繁殖 / 喂食 / 驯服 / 骑乘 | 全部禁用；同类不索敌、口水不伤同类 |
| 扫射 | `targetSelector` 始终为空，反击由 `damage()` 自行计数 |

## 3. 阶段与形态

### 3.1 阶段表

阶段按**当前血量比例**动态取档；回血跨过阈值会退回低阶段并撤掉高阶增益，但退出 Boss 形态只走 §3.3 的退回机制。

| 阶段 | 血量比例 | 护甲 | 近战 | 口水 | 声波 | 追击 / 脱锁 | 常驻增益 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | ≥80% | 5 | ≤5 格：5 | 6~24 格：3，无击退 | 17~24 格：6，全穿甲（仅愤怒） | 由远程 Goal 接近；>24 脱锁 | — |
| 2 | 60%≤r<80% | 10 | ≤5 格：8 | 6~16 格：4，击退 I | >16~32 格：8 | 停在 16 格；>32 脱锁 | 抗性提升 I、速度 I |
| 3 | 30%<r<60% | 15 | ≤5 格：11（基础 8 + 力量 I +3；其中 4 穿甲） | 6~16 格：5（3 穿甲），击退 II | >16~48 格：10 | 停在 16 格；永不脱锁 | 抗性提升 I、速度 I、力量 I |
| 4 | ≤30% | 20 | ≤5 格：13（基础 10 + 力量 I +3；其中 5 穿甲） | 6~16 格：6（4 穿甲），击退 II；>16~24 格随机档 | >24~64 格：14；>16~24 格随机档 | 停在 32 格；>64 仅追且速度再 +1；永不脱锁 | 抗性提升 I、速度 I、力量 I + 额外增益 |

- 阶段 2/3 的声波区间包含“边追边打”段（>16~32 / >16~48）；阶段 4 的 >24~64 格也是边追边打声波，>64 格只追不打。
- 阶段 4 的 >16~24 格随机档：每次攻击判定 75% 口水 8 点（无穿甲、击退 II），25% 声波 12 点（立即开炮，不蓄力）。
- 所有阶段的近战接管距离统一为 5 格；护甲韧性恒为 0。近战表值是写入 `Attack Damage` 的基础攻击力，实际命中读取最终属性值：原版力量 I 每级 +3 点攻击力，因此阶段 3/4 实际为 11/13 点（外部力量/虚弱同样生效）。
- 阶段 1 的接近/停距由原版 `ProjectileAttackGoal` 决定（代码没有单独限制 8 格）；`CombatProfile.chaseStopRange` 只在阶段 2~4 的 Boss 走位里生效。

### 3.2 形态进入与增益

- 血量 <80% 且（未退回或重新获得目标）→ 进入 Boss 形态：体型 2 倍、阶段下限 2、释放一次 `dust_color_transition` 粒子。
- Boss 形态常驻抗性提升 I（无限时长，实际减伤）；阶段 3+ 再挂力量 I（无限时长，实际把攻击力属性从基础 8/10 提高 3 点并用于近战结算）；速度由 `updateMovementSpeed` 维持无限时长（空闲 I，追逐 II）。每 tick 比较属性**基础值**决定是否重算，避免力量修饰导致每 tick 误判重设。
- 回血跨过阈值：阶段按当前血量降档，力量 I 在回到 60% 以上时移除；抗性/速度随 Boss 形态保留。
- 阶段 4 触发：血量从 >30% 跌破 ≤30%，冷却 60 秒（1200 tick）已好 → 获得抗性 I、生命恢复 II、速度 I、力量 I、伤害吸收 I，各 3 分钟（3600 tick），并释放一次 `totem_of_undying` 粒子；可重复触发。

### 3.3 退回普通形态

- Boss 形态连续 600 tick（30 秒）没有目标 → 退回普通形态：体型 1 倍、护甲 5、力量/抗性移除、血条收起、阶段回到 1。
- 退回后血量仍 <80% 时保持普通形态；**重新获得目标**（被打、被激怒、进入硬锁）会立刻再次变身。
- 回血到 ≥80% 清除 `bossFormDormant`，下次掉到 80% 以下仍照常变身。

### 3.4 索敌

- **挑衅者资格**：只有「攻击过姚永寿」或「发出过被它听到的声音」的玩家才能成为目标。听到的声音沿用 §4.1 的 20 格、振动/音效补充、羊毛遮挡、死亡/旁观过滤与 2 tick 配对规则；被玩家造成有效伤害即记为攻击挑衅。资格一旦建立不随愤怒衰减，阶段 2+ 也保持；玩家离线、死亡、旁观时随仇恨一起清除，退回普通形态触发 `clearHearing()` 时也清除。
- 阶段 1：保留听觉/愤怒、好奇、受击反击；目标只来自愤怒（听到声音）或受击反击（被攻击），目标跑出 24 格脱锁。没有攻击也没有发出被听到声音的玩家不会被锁定。
- 阶段 2：不再因声音增加愤怒或产生好奇/声波，只把发声者记为挑衅者；在挑衅者中硬锁当前/最近目标，超过 32 格脱锁（回到 32 格内且仍是挑衅者才重新锁定）。从未挑衅的玩家即使离得更近也不会被选中。
- 阶段 3/4：同样只在挑衅者中选目标，优先上次攻击它的挑衅者，其次当前/最近的挑衅者；**永不因距离脱锁**。Boss 阶段没有任何挑衅者时不索敌，连续 600 tick 无目标按 §3.3 退回普通形态。
- 被玩家打中时刷新脱战回血计时；阶段 3/4 还会把攻击者记为硬锁目标。Boss 阶段玩家攻击/发出被听到声音只登记挑衅者资格，不写入阶段 1 的愤怒值，也不触发好奇。

## 4. 听觉、挑衅者与愤怒（愤怒仅阶段 1）

### 4.1 声音来源

| 来源 | 注入点 | 说明 |
| --- | --- | --- |
| 原版振动（主） | 实体实现 `Vibrations` | 只收 `WARDEN_CAN_LISTEN`、发射者为玩家；20 格 |
| 玩家音效（补充） | `PlayerEntity#playSound` 的 HEAD（`PlayerSoundMixin`） | 只补"同一动作没有 GameEvent"的声音；2 tick 配对 |

- 振动按距离延迟约 1 格 = 1 tick；`accepts` 同 tick 记标记，音效靠标记去重。
- 丢弃：客户端世界、死亡、旁观者、`.death` 音效；怪物/爆炸/发射器不算。
- 羊毛按 `BlockTags.OCCLUDES_VIBRATION_SIGNALS` 遮挡；潜行脚步声被振动忽略、音效补充关闭。
- 阶段 2+：仍接收玩家振动/音效补充用于登记挑衅者，但不增加愤怒、不写配对标记、不触发好奇或声波；死亡/旁观/遮挡过滤不变。

### 4.2 分类、挑衅者与愤怒

| 来源 | 类别 | 愤怒 |
| --- | --- | --- |
| `STEP` / `HIT_GROUND` / `ENTITY_DAMAGE` | 小噪音 | +5，每类 5 秒限一次 |
| 其余 `GameEvent` / 未记录音效 | 大噪音 | +12 |

- 每玩家独立 0~100；每 20 tick 全体 -1；`<30` 冷静、`30~99` 警觉、`100` 激怒；声波进入 100、退出 `<90`。
- prime suspect：愤怒最高的存活玩家，同分取最近。
- 挑衅者：能增加愤怒的声音（大/小噪音、音效补充）与玩家造成的有效伤害自动登记；阶段 2+ 的攻击/被听到声音只登记资格，不增加愤怒。资格独立于愤怒、不随 20 tick 衰减；同一玩家在清零前一直是挑衅者。
- 玩家离线、死亡或旁观时，服务端每个 tick 都把该玩家的愤怒、挑衅者资格连同配对、限频记忆一起清除，并清掉指向该玩家的当前目标、受击反击、`sonicTarget`、阶段 3/4 `lockTarget`：下线/死亡后仇恨立即消失，重连或复活（同一 UUID）从 0 重新累计，不继承旧仇恨；其他有效玩家的条目与记忆不受影响。

### 4.3 好奇

- 冷静且无目标时听到声音：转向声源 40 tick、40 tick 冷却；目标/声波/锁定出现立即停止。
- 好奇只转头，不改变寻路，期间不让玩家注视打断。

### 4.4 阶段 1 档位行为

| 状态 | 行为 |
| --- | --- |
| 冷静 | 好奇；`<30` 清空目标 |
| 警觉 | 锁 prime suspect；24 格内追击、6~24 格吐口水 |
| 激怒 | 17~24 格改放声波，6~16 格仍吐口水，>24 格脱锁 |
| 受击反击 | 每次被打最多还手 3 次（口水/近战都算），5 秒超时 |

### 4.5 注视静止（非 Boss）

- 判定：32 格内任一存活、非旁观玩家，其视线方向与「玩家眼睛 → 姚永寿眼睛」的夹角 ≤ 60°（`GazeWatch.MAX_ANGLE_DEGREES`）。
- 适用状态：仅非 Boss 形态且**无目标**（空闲／游走）；一旦锁定目标进入战斗就不生效。
- 效果：每个 tick 取消寻路，原地不动；攻击与注视机制不变。
- Boss 形态（<80%）不受影响。
- 遮挡：玩家眼睛到姚永寿眼睛的连线上有方块碰撞箱时不算注视（玻璃、树叶这类有碰撞箱的也算挡住）。
- 采样：每 5 tick 跑一次，最多 0.25 秒延迟；只影响静止与 `GAZE` 日志，不影响攻击。

### 4.6 空闲跟随与传送

- 目标玩家超过 48 格时触发空闲传送：在 18~22 格、偏角 35°~145° 的扇区找 3×3×4 空地，再按 48~64 格的 fallback 重试。
- 所有候选落点的 3×3 足迹必须完整位于 `WorldBorder` 内；中心或任意一格越界就跳过，继续换高度/采样点，不得把实体送出世界边界。
- 近点与 fallback 都找不到合法落点时，保持原位并在 100 tick 后重试。

## 5. 攻击

### 5.1 Goal 优先级

`initGoals()` 先 `super.initGoals()`，随后 `goalSelector` 与 `targetSelector` 全部清空，再按表重建：

| 优先级 | Goal | 参数 | 职责 |
| --- | --- | --- | --- |
| 0 | `SwimGoal` | — | 浮水 |
| 1 | `CuriousLookGoal` | — | 阶段 1 好奇看声源 |
| 2 | `CloseMeleeGoal` | 速度 1.2，`pauseWhenMobIdle = true` | 5 格内近战；声波蓄力中让路 |
| 3 | `ProjectileAttackGoal` | 速度 1.25，间隔 34 tick，射程 24 | 阶段 1 走近并吐口水；Boss 阶段只留视线 |
| 6 | `IdleWanderGoal` | 速度 1.0 | 游荡；16~32 格站定看人 |
| 7 | `CalmLookAtEntityGoal` | 玩家，8 格 | 看人；好奇期间让位 |
| 8 | `CalmLookAroundGoal` | — | 随机张望 |

Boss 阶段的走位与远程攻击统一由 `updateBossCombat` 接管，远程 Goal 不再抢路。

### 5.2 口水

| 阶段 | 伤害 | 穿甲 | 击退 | 射程 |
| --- | --- | --- | --- | --- |
| 1 | 3 | 0 | 无 | 6~24 |
| 2 | 4 | 0 | 0.9（I） | 6~16 |
| 3 | 5 | 3 | 1.4（II） | 6~16 |
| 4 | 6 | 4 | 1.4（II） | 6~16 |
| 4 随机档 | 8 | 0 | 1.4（II） | >16~24 |

- 弹体：自有实体类型 `hush:yao_spit`（`ModEntities.YAO_SPIT`）+ `YaoYongshouSpitEntity`；发射时写入伤害/穿甲/击退，渲染复用原版 `LlamaSpitEntityRenderer`。
- 弹道：出膛点 `(x, eyeY - 0.1, z)`；速度 2.5，散布 0.4；重力补偿 `0.5 × 0.06 × t²`（`t = 水平距离 / 2.5`）。
- 音效：`hush:entity.yao_yongshou.spit`。
- 伤害类型 `hush:yao_spit`（`scaling: never`）；穿甲部分由 `YaoArmorPiercingDamageSource` + `LivingEntityArmorMixin` 处理。
- 无效目标：发射者、同类、非 `LivingEntity`；击退无论伤害是否生效都结算。

### 5.3 近战

- `CloseMeleeGoal` 优先级 2，`canStart` 与 `shouldContinue` 都卡 5 格。
- 伤害类型 `hush:yao_melee`（`scaling: never`，和平难度同样生效），抗性/盾牌照常结算。
- 总伤害读取最终 `GENERIC_ATTACK_DAMAGE` 属性（不是直接读表值）：阶段基础 5/8/8/10 写入属性基值，阶段 3/4 的常驻力量 I 按原版再 +3，实际近战为 5/8/11/13；外部施加的力量/虚弱同样参与。
- 阶段 3/4 的部分伤害走 `YaoArmorPiercingDamageSource`；穿甲点数不参与护甲减伤，其余照常。
- 命中后向上顶 `0.4 × (1 - 击退抗性)`；挥击动画与 `dust_pillar` 按挥击触发，不要求伤害结算成功。

### 5.4 声波

- 触发：阶段 1 愤怒 100 且目标在 24 格内；阶段 2+ 硬锁且目标进入声波区间。
- 节拍：0 tick 播放蓄力音；34 tick 开炮；160 tick 归零进入下一轮。
- 伤害 6/8/10/14，伤害源 `minecraft:sonic_boom`（`scaling: always`，全额无视护甲，和平难度归零）。
- 粒子沿射线每格 1 个 `SONIC_BOOM`；音效 `hush:entity.yao_yongshou.sonic_boom`。
- 击退：水平 `2.5 × (1 - 击退抗性)`、竖直 `0.5 × (1 - 击退抗性)`，仅伤害结算成功时生效。
- 声波蓄力开始后必须先把这一发打完（近战让路）；阶段 4 的 >16~24 随机档声波是立即开炮，不蓄力。

### 5.5 挨打反击（仅阶段 1）

- `damage()` 结算成功且攻击者为非同类 `LivingEntity`：`revengeMode = true`、`revengeShots = 3`、`revengeDeadline = now + 100`、锁定攻击者。
- 每次 `shootAt`/`tryAttack` 命中扣 1；扣到 0 或超时清空攻击者与目标。
- 进入声波、变身 Boss 都会清掉反击状态。

## 6. 数值总表

| 常量 | 值 | 含义 |
| --- | --- | --- |
| `HEARING_RANGE` | 20 格 | 阶段 1 听觉半径 |
| `MAX_CHASE_RANGE` | 24 格 | 阶段 1 脱锁距离 |
| `PHASE_2_HEALTH_RATIO` / `PHASE_3_HEALTH_RATIO` / `PHASE_4_HEALTH_RATIO` | 0.8 / 0.6 / 0.3 | 阶段阈值 |
| `PHASE_2_GIVE_UP_RANGE` | 32 格 | 阶段 2 脱锁距离 |
| `PHASE_4_CHASE_ONLY_RANGE` | 64 格 | 阶段 4 只追不打的分界 |
| 追击停止距离 | 16 / 16 / 32 格（阶段 2~4） | 阶段 1 由远程 Goal 接近，不查表 |
| `NORMAL_ARMOR` / `PHASE_2_ARMOR` / `PHASE_3_ARMOR` / `PHASE_4_ARMOR` | 5 / 10 / 15 / 20 | 护甲 |
| `ARMOR_TOUGHNESS` | 0 | 护甲韧性 |
| 近战基础伤害 / 穿甲 | 5/0、8/0、8/4、10/5 | 阶段 1~4 写入 `Attack Damage` 属性基值；力量 I 再 +3，阶段 3/4 实际近战 11/13（穿甲仍 4/5） |
| 口水伤害 / 穿甲 / 击退 | 3/0/0、4/0/0.9、5/3/1.4、6/4/1.4 | 阶段 1~4 |
| 阶段 4 随机口水 | 8 点、无穿甲、击退 1.4 | >16~24 格 |
| 声波伤害 | 6 / 8 / 10 / 14 | 阶段 1~4 |
| `SONIC_CHARGE_TICKS` / `SONIC_INTERVAL_TICKS` | 34 / 160 tick | 声波蓄力/循环 |
| `SPIT_COOLDOWN_TICKS` | 34 tick | 口水间隔 |
| `PHASE_4_BUFF_TICKS` / `PHASE_4_BUFF_COOLDOWN_TICKS` | 3600 / 1200 tick | 阶段 4 增益时长/冷却 |
| `BOSS_FORM_HEALTH_RATIO` / `BOSS_FORM_REVERT_TICKS` | 0.8 / 600 tick | Boss 变身/退回 |
| `BOSS_SCALE` / `NORMAL_SCALE` | 2 / 1 | 体型 |
| `OUT_OF_COMBAT_REGEN_TICKS` | 200 tick | 脱战回血 |
| 速度 | 空闲 III；阶段 1 追逐 I；阶段 2+ 追逐 II；阶段 4 >64 格追逐 III | 由 `updateMovementSpeed` 管理 |
| `IDLE_LOOK_RANGE_SQUARED` / `IDLE_KEEP_DISTANCE` / `IDLE_APPROACH_SQUARED` | 400 / 16 / 1024 | 空闲跟随 |
| `IDLE_TELEPORT_DISTANCE_SQUARED` | 2304 | >48 格传送 |
| 传送半径 / 偏角 | 18~22 格 / 35°~145° | 空闲传送 |
| `TELEPORT_ATTEMPTS` / `TELEPORT_RETRY_TICKS` | 6 / 100 tick | 传送尝试与重试 |
| `REVENGE_SHOT_LIMIT` / `REVENGE_TIMEOUT_TICKS` | 3 / 100 tick | 反击 |
| `ANGER_*` | 见 §4.2 | 愤怒参数 |
| `CURIOUS_DURATION_TICKS` | 40 tick | 好奇 |
| `SPEED_TRAIL_PARTICLE_INTERVAL_TICKS` | 4 tick | 速度拖尾 |
| `BOSS_XP_REWARD` | 500 | 掉落经验 |

## 7. 音效与文本

| 事件 ID | 复用的原版事件 | 字幕键 | 中文文案 |
| --- | --- | --- | --- |
| `hush:entity.yao_yongshou.ambient` | `minecraft:entity.llama.ambient` | `subtitles.hush.entity.yao_yongshou.ambient` | 姚永寿：吼叫 |
| `hush:entity.yao_yongshou.hurt` | `minecraft:entity.llama.hurt` | `...hurt` | 姚永寿：受伤 |
| `hush:entity.yao_yongshou.death` | `minecraft:entity.llama.death` | `...death` | 姚永寿：死亡 |
| `hush:entity.yao_yongshou.spit` | `minecraft:entity.llama.spit` | `...spit` | 姚永寿：吐口水 |
| `hush:entity.yao_yongshou.sonic_charge` | `minecraft:entity.warden.sonic_charge` | `...sonic_charge` | 姚永寿：蓄力 |
| `hush:entity.yao_yongshou.sonic_boom` | `minecraft:entity.warden.sonic_boom` | `...sonic_boom` | 姚永寿：音波尖啸 |

死亡信息：`death.attack.yao_spit` → `%1$s 被 %2$s 的口水淹死了`；`death.attack.yao_melee` → `%1$s 被 %2$s 一巴掌拍死了`。

## 8. 资源契约

| 文件 | 作用 |
| --- | --- |
| `assets/hush/sounds.json` | 6 个自定义事件，全部 `{"type": "event"}` 转发原版事件 |
| `assets/hush/lang/zh_cn.json` / `en_us.json` | 实体名、物品名、字幕、死亡信息 |
| `data/hush/damage_type/yao_spit.json` | 口水伤害类型（`scaling: never`） |
| `data/hush/damage_type/yao_melee.json` | 近战伤害类型（`scaling: never`） |
| `assets/hush/models/item/yao_yongshou_spawn_egg.json` | 平面刷怪蛋模型（无 parent、无厚度） |
| `assets/hush/textures/item/yao_yongshou_spawn_egg.png` | 刷怪蛋贴图 |
| `data/hush/structure/classroom.nbt` | 平原村庄教室模板（当前为占位：原版平原小房屋 `plains_small_house_1` + 姚永寿实体 NBT） |

## 9. 不变量

1. `targetSelector` 始终为空；反击只由 `damage()` 计数。
2. 同类永不被 `setTarget` 接受，口水永不伤害同类。
3. 阶段 1 的远程手段由愤怒档位决定：警觉吐口水、100 激怒只在 17~24 格放声波；6~16 格仍吐口水。
4. 5 格内不生成口水（所有阶段）；声波蓄力开始后必须先打完这一发。
5. 阶段 2+ 不因声音积累愤怒、好奇或声波，但会把被听到的发声者登记为挑衅者；只在挑衅者中索敌，阶段 2 超 32 格脱锁，阶段 3/4 永不因距离脱锁。
6. 阶段 4 的 >16~24 格随机档：75% 口水 8 点、25% 声波 12 点，均带击退。
7. 没有幼年、繁殖、骑乘与箱子：基类是 `PathAwareEntity`，`isBaby()` 恒 false，`interactMob` 返回 `PASS`。
8. 音效事件必须用 `{"type": "event"}` 转发；刷怪蛋模型不能写 `"item/generated"` parent。
9. 口水与近战的伤害类型必须 `scaling: never`；声波用 `minecraft:sonic_boom`。
10. 部分穿甲只能由 `YaoArmorPiercingDamageSource` + `LivingEntityArmorMixin` 实现：入参先减穿甲值，护甲结算后加回；不能拆成两次 `damage()`（会触发无敌帧）。
11. Boss 形态退回只在连续 600 tick 无目标时发生；退回后血量仍 <80% 时必须重新获得目标才再次变身。
12. 护甲每 tick 按阶段重算：5/10/15/20，韧性恒 0；`Attack Damage` 属性基值同步为基础近战 5/8/8/10，实际近战读取最终属性值（力量 I 在阶段 3/4 实际 +3）；阶段重算比较属性基础值，不能比较会被状态效果修改的最终值。
13. 脱战回血只在玩家 200 tick 未造成伤害且未满血时挂生命恢复 I；满血或被再次打中立即移除。
14. 听觉只有一个愤怒入口：振动为主，音效只补没有 GameEvent 的声音（2 tick 配对）。
15. 愤怒每玩家独立 0~100、每 20 tick -1；声波进入 100、退出 `<90`。
16. 好奇只在阶段 1 冷静且无目标时触发：40 tick、40 tick 冷却；目标/声波/Boss 形态立即停止。
17. `Vibrations` 必须在服务端每 tick 推进 `Vibrations.Ticker.tick`，并在 `updateEventHandler` 交给回调。
18. 阶段 4 额外增益由「跌破 30%」事件触发，冷却 1200 tick，可重复；不能每 tick 重刷。
19. 平原村庄教室只走普通平原村庄的 `minecraft:village/plains/houses` 主池：每个村庄只判定一次、`CHANCE_PERCENT = 80`；命中后最多建成一间，未命中或已建成后不再提供；不覆盖原版 `houses.json`，僵尸村庄与其他群系不受影响。
20. 教室里的姚永寿来自模板 NBT：`CustomName` 为 `{"text":"姚永寿"}`、`PersistenceRequired:1b`、无 `UUID`、不使用刷怪笼；每个教室实例固定一只。

21. 玩家死亡、离线或旁观后不得保留其愤怒或挑衅者资格：服务端每 tick 调用 `AngerLedger.retainPlayers`，只保留在线、存活且非旁观的玩家；被移除者的 `anger`、`provokers` 与 `lastGameEvent`/`lastSupplement`/`lastWalk`/`lastJump`/`lastHurt` 一并清除，同时清空指向该玩家的当前目标、反击/攻击者、`sonicTarget`、阶段 3/4 `lockTarget` 并停止寻路；重连/复活后不会恢复旧仇恨。
22. 未攻击过姚永寿且未发出被它听到声音的玩家不得成为目标：阶段 1 只由愤怒/受击反击产生目标；阶段 2+ 的 `resolveBossTarget` 只能选挑衅者（阶段 3/4 优先上次攻击者，其次当前/最近挑衅者），不得回退到任意 `nearestPlayer`。Boss 接收声音只登记挑衅者资格，不增加愤怒/好奇。

## 10. 验收用例

| 编号 | 场景 | 操作 | 期望 |
| --- | --- | --- | --- |
| A1 | 阶段 1 听觉 | 20 格内走路 10 秒 | 只好奇转头，不锁定 |
| A2 | 警觉 | 5 秒挖 3 个方块 | 锁定并吐口水（3 点） |
| A3 | 阶段 1 脱锁 | 跑出 24 格 | 放弃追击 |
| A4 | 阶段 1 声波 | 5 秒挖 9 个方块并站在 20 格 | 只放声波（6 点），17 格内改吐口水 |
| A5 | 护甲 | 依次打到 70/50/20 血 | 护甲 10/15/20 |
| A6 | 阶段 2 脱锁 | 80%~60% 时跑出 32 格 | 放弃目标；回 32 格内重新锁定 |
| A7 | 阶段 3 锁定 | 打到 50% 后跑出 100 格 | 仍锁定并追击，不脱锁 |
| A8 | 阶段 4 锁定 | 打到 25% 后跑出 100 格 | 仍锁定，>64 格只追不打、速度更快 |
| A9 | 近战伤害 | 各阶段贴脸 | 5 / 8 / 11 / 13 点（阶段 3/4 为基础 8/10 + 力量 I 3）；阶段 3 有 4 点穿甲、阶段 4 有 5 点 |
| A10 | 口水伤害 | 各阶段 10 格 | 3 / 4 / 5 / 6 点；阶段 3/4 分别 3/4 点穿甲 |
| A11 | 击退档 | 各阶段口水命中 | 阶段 1 无击退，阶段 2 击退 I，阶段 3/4 击退 II |
| A12 | 阶段 4 随机档 | >16~24 格反复挨打 | 约 3:1 出现口水 8 点 / 声波 12 点 |
| A13 | 声波伤害 | 各阶段站在声波段 | 6 / 8 / 10 / 14 点，全额无视护甲 |
| A14 | 阶段 4 增益 | 从 31% 打到 29% | 获得 5 种 3 分钟增益 + 图腾粒子 |
| A15 | 阶段 4 冷却 | 1 分钟内反复跌破 30% | 只触发一次；1 分钟后再跌破可再触发 |
| A16 | 回血降档 | 阶段 3 回血到 70% | 护甲回 10、力量消失、攻击力回到基础 8；仍是 Boss 形态 |
| A17 | 退回普通 | 80%~60% 脱锁 30 秒 | 体型 1 倍、护甲 5、血条收起；再被打重新变身 |
| A18 | Boss 听声只记资格 | 阶段 2+ 已有目标时另一玩家在 20 格内挖方块 | 不增加愤怒/好奇，不抢走当前目标；该发声者被登记为挑衅者，原目标失效后才可能被选中 |
| A19 | 反击上限 | 阶段 1 打它一下后不还手 | 最多还手 3 次即停 |
| A20 | 刷怪蛋 | 对地面与对实体使用 | 只生成成年体 |
| A21 | 同类 | 两只贴在一起 | 不互殴、口水不伤同类 |
| A22 | 和平难度 | 和平难度下被口水/近战命中 | 仍造成对应伤害（穿甲部分照样生效） |
| A23 | 创造模式近战 | 创造模式贴身被打 | 不掉血，但播放抡臂与尘柱 |
| A24 | 死亡脱战 | 目标被击杀 | 当 tick 清目标、反击/攻击者、声波/硬锁与寻路，并清除该玩家的愤怒、挑衅者资格及配对/限频记忆 |
| A25 | 掉落经验 | 玩家击杀 | 500 点经验 |
| A26 | 常驻 | 跑远再回来 | 实体仍在原地 |
| A27 | 空闲距离 | 召唤后跑出 40 格 | 20 格内注视、16~32 格站定、>48 格传送侧前方约 20 格 |
| A28 | 透明穿甲 | 高护甲目标挨阶段 3 近战 | 总伤害 11 点中 4 点不受护甲影响，其余 7 点照常减伤 |
| A29 | Boss 血条 | 阶段 2/3/4 | 顶部血条随血量下降；阶段 4 紫色 +「（狂暴）」 |
| A30 | 改名字幕 | 触发各类音效 | 字幕均为「姚永寿：…」，ID 前缀为 `hush` |
| A31 | 隔墙注视 | 玩家在墙后注视 | 不进入注视静止、不打 `GAZE` 日志；拆墙后恢复 |
| A32 | 传送边界 | 世界边界收紧到玩家附近后跑出 48 格 | 不传送到边界外；无合法落点时留在原位并重试 |
| A33 | 玩家死亡复活 | 把玩家愤怒打到激怒/警觉或 Boss 锁定后击杀，待复活后回到 20 格内且不发出新噪音 | 不再沿用旧仇恨：无目标、无声波、不吐口水、无硬锁；重新制造噪音/攻击才会重新积累 |
| A34 | 玩家离线重连 | 激怒/攻击后让玩家离线，再以同一 UUID 重连并靠近，不攻击也不发声 | 离线时日志清空账本并清掉目标/锁；重连后视为未挑衅，不锁定、不攻击；新攻击或新声音后才重新被索敌 |
| A35 | 无端路人不索敌 | Boss 阶段 2/3/4，一个从未攻击且未发声的玩家站在另一个已挑衅玩家更近处 | 不锁定、不攻击无端路人；只攻击挑衅者；若一直没有挑衅者则无目标 |
| A36 | 声音单独构成挑衅 | Boss 阶段无目标时，未攻击的玩家仅在 20 格内跳一下（HIT_GROUND） | 玩家被登记为挑衅者，Boss 开始锁定并按其阶段攻击；期间其他无端玩家仍不被索敌 |
| A37 | 阶段 2/3 常驻增益 | 把满血实体依次改到 70 / 55 或打到对应血量 | 阶段 2：抗性提升 I、速度（无限时长）生效，20 原始伤害经护甲 10 与抗性 I 后只掉 14.72；阶段 3：追加无限力量 I，攻击力最终 11（基础 8 + 3），对无甲生存玩家近战实际 11 点；不再每 tick 刷 `FORM` |

冒烟测试固定使用 Carpet **1.4.147**（`f2mvlGrg`，SHA-512 `e6f33d…04151`），只作测试依赖；版本或校验不匹配时下载失败，不自动换最新版。

### 10.1 村庄教室验收

| 编号 | 场景 | 操作 | 期望 |
| --- | --- | --- | --- |
| G1 | 模板直放 | `/place template hush:classroom` 一次 | 模板加载成功，恰好一只 `hush:yao_yongshou`，名字为「姚永寿」，`PersistenceRequired:1b`，血量 100 |
| G2 | 常驻 | 放置后卸载区块/重启再靠近 | 姚永寿仍在教室内，不自然消失 |
| G3 | 多次放置 | 连续放置两个教室模板 | 每份各一只、互不共享血量，UUID 不重复 |
| G4 | 自然生成 | 新建普通平原村庄 | 约 80% 的村庄有一间教室，且每个已生成村庄最多一间；判定见 §12.2 |
| G5 | 范围 | 僵尸村庄、沙漠/热带草原/雪原/针叶林村庄 | 不会被插入 `hush:classroom` |
| G6 | 替换模板 | 用自己制作的教室 NBT 覆盖 `data/hush/structure/classroom.nbt` | 无需改代码或池文件，新村庄使用新模板；模板内保留姚永寿实体 NBT |
| G7 | 重载世界 | 教室所在区块卸载后重进 | 教室实体仍在、名字仍为「姚永寿」，不重复生成 |

## 11. 已知限制

- 刷怪蛋是单面平面模型：侧视是一条线，掉落物转到背面看不到图案。
- 创造模式玩家免疫伤害：口水只击退；近战与声波不结算伤害，近战的动作与尘柱照常播放，声波只剩粒子与音效。
- 声波沿用 `minecraft:sonic_boom`（`scaling: always`），和平难度归零。
- 部分穿甲通过 Mixin 修改护甲结算；与重定向 `LivingEntity#applyArmorToDamage` 的模组可能冲突。
- 听觉只统计玩家；振动按距离延迟结算，最远 20 格时最多晚 1 秒；待处理振动不写 NBT。
- 音效补充靠 2 tick 配对，间隔超过 2 tick 时可能重复计一次或漏计。
- 愤怒与挑衅者资格只保存在实体内存，不写 NBT；退出 Boss 形态、卸载重载或服务器重启后，玩家需重新攻击或发出被听到的声音才会再次成为挑衅者（旧愤怒同样不保留）。
- 阶段 4 的「狂暴」只改血条表现，不改攻速与伤害。
- 改名后旧存档中的 `firstmob:` 实体不再注册，需要重新召唤。

## 12. 生成方式：平原村庄教室

教室是平原村庄房屋池里的一个**模板**，不是独立的 `worldgen/structure`；它随普通平原村庄生成，不再只是刷怪蛋或 `/summon` 的演示内容。原 `hush:shrine` 占位方案废弃，不保留别名。

### 12.1 模板与资源

- 模板 ID：`hush:classroom`；资源随模组 jar 发布：`src/main/resources/data/hush/structure/classroom.nbt`。验收用 `/place template hush:classroom`，不要用 `/place structure`。
- **当前占位**：模板以原版 `minecraft:village/plains/houses/plains_small_house_1`（7×7×7 的普通平原小房屋）为底复制而来，另做两处改动并写入姚永寿实体：`building_entrance`（`[0,0,3]`）与 `bottom`（`[3,0,3]`）两个 Jigsaw 的 `pool` 都改为 `minecraft:empty`（不再向外接街道或生成村民，`name`/`target`/`joint`/`final_state` 保留）；它不是实际教室模型。**为什么不用大占位**：先前用 `plains_library_1`（11×10×17）时因占地大，许多命中后的教室在房屋槽位放不下，本地 74 个村庄仅 21 间真正落下；换 7×7×7 小房屋后 64 次命中全部落下。用户进入游戏制作教室并导出 NBT 后，**直接覆盖该文件即可**，不需要改代码、ID 或房屋池；新生成的村庄会使用新模板。
- 模板至少保留一个朝街的 `building_entrance` Jigsaw：`name` 与 `target` 均为 `minecraft:building_entrance`、`joint` 为 `aligned`；街道一侧的 Jigsaw 用 `pool = minecraft:village/plains/houses` 来拼接它。占位模板自身的两个 Jigsaw 的 `pool` 均为 `minecraft:empty`，只被街道拼接、不再向外接子部件；自制模板建议同样留空。
- 池元素由 `ClassroomStructure` 在代码里提供：`legacy_single_pool_element`、`location = hush:classroom`、`projection = rigid`、无额外处理器；不向仓库添加数据包，**不覆盖**原版 `minecraft:village/plains/houses` 池 JSON。
- 模板 `entities` 固定放一只 `hush:yao_yongshou`：
  - `id = hush:yao_yongshou`，`CustomName = '{"text":"姚永寿"}'`，`CustomNameVisible = 1b`；
  - `PersistenceRequired = 1b`，`Health = 100.0f`；
  - **不写 UUID**（原版放置时移除旧 UUID 再分配，复制不会产生重复 UUID）；不使用刷怪笼。
  - 占位位置为模板坐标 `(3.5, 1.0, 3.5)`、`blockPos = [3, 1, 3]`（小房屋一层室内靠中央、脚下为地板、两格净空）；换成自制模板时请在导出前把实体放在教室内的安全落脚点。
- 每个教室实例固定一只；用 `/place template` 或结构方块多次放置时每份各一只。战斗数值与阶段仍只由 `CombatProfile` 决定。

### 12.2 生成规则（代码）

- 只处理**普通平原村庄**：`VillageClassroomMixin` 仅当 `StructurePoolBasedGenerator.StructurePoolGenerator` 抽取的主池对象就是 `minecraft:village/plains/houses` 时介入。僵尸村庄使用 `minecraft:village/plains/zombie/houses`，沙漠/热带草原/雪原/针叶林村庄使用各自池，都不会被插入教室。
- 概率固定：`ClassroomPolicy.CHANCE_PERCENT = 80`、`ROLL_BOUND = 100`。每个村庄生成器（即每个平原村庄）第一次遇到普通房屋池时，用本次村庄生成的随机数 `nextInt(100)` 判定一次：`0..79` 命中（恰好 80 个值），`80..99` 不命中。之后同一实例不再重掷；概率不按房屋池权重或槽位数折算。
- 命中后的放置：把 `hush:classroom` 池元素放到当前房屋池候选列表**首位**，其余原版候选保持原洗牌顺序跟在后面。原版 Jigsaw 的旋转、碰撞与占用检查照常执行；放不下时自然落到后面的普通候选，并在后续房屋槽位继续尝试教室，直到成功或村庄生成结束。
- **每村最多一间**：`ClassroomPolicy.markBuilt()` 只在 `children` 部件列表里确认出现本次注入的教室元素实例后调用；一旦建成，`shouldOffer()` 永远为 false，后面的槽位不再插入；每次候选列表最多只插入一次；未命中的村庄永远不提供。因此同一村庄不可能出现第二间。
- 已知边界：如果某个村庄完全没有可容纳任何候选（含教室）的房屋槽位，命中也不会凭空造出位置；正常生成的普通平原村庄都会经房屋池，实际比例以自然生成为准（见 CHANGELOG 的本地采样记录）。
- 生成只影响新生成的村庄；旧存档里已经生成过 StructureStart 的村庄不会补发教室。
- 不改变 `SpawnGroup.MISC`、`setPersistent()`、自然刷怪与怪物上限；实体平时只在教室附近按现有战斗 AI 行动。

### 12.3 验收

见 [§10.1 村庄教室验收](#101-村庄教室验收)；纯概率状态机由 `ClassroomPolicyTest` 覆盖。
