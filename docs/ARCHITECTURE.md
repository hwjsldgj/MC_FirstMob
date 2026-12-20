# 架构

本文件描述包职责、依赖方向与拆分状态。行为与数值仍以 [SPEC](SPEC.md) 为准，原版依赖取舍见 [COUPLING](COUPLING.md)。

## 1. 原则

1. **单一职责**：一个类只回答一个问题；实体类只做「编排 + 状态持有」，不实现可以独立测试的规则。
2. **依赖单向**：`client → registry → entity → combat / hearing / visual / mixin`；底层包不得反向引用实体。
3. **纯逻辑可单测**：不触碰 Minecraft 类型的逻辑放独立类，用 JUnit 覆盖；触碰原版的逻辑靠构建 + 游戏内验收。
4. **一步一提交**：每次只搬一块，构建通过、行为不变再进入下一块。

## 2. 包结构

```
com.example.hush
├── Hush                     入口：注册三件套 + 创造栏
├── combat/                  纯数值、纯几何与状态机
│   ├── CombatProfile        阶段表（阈值/护甲/伤害/距离/节奏）
│   ├── GazeWatch            「玩家是否注视目标」的角度/距离判定
│   ├── SonicCycle           声波蓄力/间隔节拍（Boss 与阶段 1 各一个实例）
│   ├── AttackBand           距离 → 攻击档（近战/口水/随机/声波/只追）
│   ├── SonicBarrage         60 秒无实际伤害计时与 2 次声波实际命中（无伤声波状态机）
│   ├── DashState            200 tick 停滞窗口、冲刺触发与 600 tick 上限
│   ├── ClearArea            入场清场相对支撑块的 5³/7³ 纯几何偏移
│   └── ClearCooldown        进入 Boss 5³ 与进入阶段 4 7³ 的两种独立 900 tick 冷却
├── hearing/                 听觉与愤怒
│   └── AngerLedger          每个玩家的愤怒、挑衅者资格、配对窗口、限频、活跃玩家衰减与死亡清理（无 Minecraft 类型）
├── entity/
│   ├── YaoYongshouEntity    编排：状态、AI 装配、战斗流程
│   ├── YaoYongshouSpitEntity 口水（自有实体类型 hush:yao_spit）
│   ├── YaoArmorPiercingDamageSource 部分穿甲的伤害源
│   ├── TeleportSearch       传送落点搜索（3×3×4 空地判定 + 世界边界足迹）
│   └── goal/                6 个 AI 目标，各自一个文件
├── visual/
│   ├── EntityParticles      粒子表现（只依赖 ServerWorld 与实体）
│   └── BossBarView          Boss 血条（追踪玩家、节流、阶段 4 样式）
├── spawn/
│   ├── ClassroomPolicy      村庄级 80% 判定与至多一次状态（无 Minecraft 类型）
│   └── ClassroomStructure   教室模板 ID、普通平原房屋池键与池元素
├── mixin/                   PlayerSoundMixin、LivingEntityArmorMixin、VillageClassroomMixin
└── registry/                ModEntities / ModItems / ModSounds
```

## 3. 状态所有权

| 状态 | 持有者 | 说明 |
| --- | --- | --- |
| `bossForm` / `bossFormDormant` / `phase` | 实体 | 形态与阶段，服务端计算；NBT 只存前两个，阶段读档重算 |
| 愤怒、挑衅者资格、音效配对、限频 | `AngerLedger` | 有单测；离线/旁观保留 `anger`/`provokers`（愤怒冻结衰减，返回后继续攻击），只清实体级当前目标/反击/声波/硬锁；死亡由 `Hush` 的 `AFTER_DEATH` → `forgetPlayerOnDeath` 即时清空；`clearHearing()` 只清愤怒/听觉记忆、保留 `provokers`；阶段 2+ 只听声音登记挑衅者、不积怒 |
| 声波节拍 | `SonicCycle` | 实体持有两个实例（Boss 阶段 / 阶段 1 各一个）；蓄力与开炮音效仍由实体触发，节拍本身有单测 |
| 无伤声波计时/计数 | `SonicBarrage` | 实体在未冲刺的服务端 tick 调用 `observe` + `advance`；四个实际伤害出口调用 `onDealtDamageToPlayer`；目标失效 `observe(null)` 清零；不写 NBT |
| 入场清场冷却 | `ClearCooldown` | 进入 Boss 的 5³ 与进入阶段 4 的 7³ 各有独立 900 tick 冷却；只在对应清场触发时重置，内存态不写 NBT |
| 冲刺状态/停滞窗口 | `DashState` | 未冲刺时喂 `tickChase(chasing,x,z)`，冲刺中 `tickDash()`、结束时 `endDash()`；冲刺目标 UUID、增益标记与接触标记由实体持有；不写 NBT |
| 好奇视线 | 实体 | `curiousPos` / `curiousUntil`，读档重置（见 SPEC 已知限制） |
| 粒子表现 | `EntityParticles` | 只读实体状态，不回写 |
| Boss 血条 | `BossBarView` | 只发给正在追踪的玩家；10 tick 节流；阶段 4 紫色「（狂暴）」 |
| 挥击动画 | 实体 `ATTACK_START_AGE` | 唯一的 `TrackedData`，客户端按 `age` 插值 |
| 教室判定/建成状态 | `VillageClassroomMixin` 持有的 `ClassroomPolicy` | 每个 `StructurePoolGenerator`（即每个村庄）一份；只掷一次 80%，确认教室进入 `children` 后封顶 |

## 4. 本次拆分状态

| 阶段 | 内容 | 状态 | 验收 |
| --- | --- | --- | --- |
| 一 | AI Goal 拆到 `entity/goal`，账本、粒子各自成类 | 已完成 | `build` 通过；21 项单测（9 + 12）；实体 1990 → 约 1600 行 |
| 二 | 声波节拍抽成 `combat/SonicCycle`，传送落点搜索抽成 `entity/TeleportSearch` | 已完成 | `build` 通过；31 项单测（9 + 12 + 5 + 5）；实体再减约 50 行 |
| 三 | 距离 → 攻击档抽成 `combat/AttackBand`，实体只负责执行 | 已完成 | `build` 通过；36 项单测；实体再减约 30 行 |
| 四 | Boss 血条抽成 `visual/BossBarView`（追踪/隐藏/刷新归它管） | 已完成 | `build` 通过；36 项单测；实体再减约 25 行 |
| 五 | 换基类（`LlamaEntity` → `PathAwareEntity`） | 已完成 | 本地冒烟 19/19（属性表、旧羊驼 NBT）；旧存档长期往返仍建议手工验一次 |
| 六 | 口水去掉 `LlamaSpitEntity` 继承，抄写原版弹道与渲染 | 未开始 | 需要游戏内验证弹道与命中，先注册自有类型（已完成） |
| 七 | 战斗相关硬编码数值并入 `CombatProfile` | 已完成 | 单测 39 条；听觉/空闲/传送常数属于各自域，保留在实体 |
| 八 | 平原村庄教室（占位模板 + Mixin 村庄级概率/封顶） | 已完成 | 单元测试 45 条（随后死亡清仇恨补至 46 条）；开发服务端 `/place template hush:classroom` 验证实体 NBT；自然村庄采样见 CHANGELOG |
| 九 | 死亡清仇恨、阶段 2/3 增益实效化、挑衅者索敌规则（当时曾把离线/旁观一并清账，阶段十已改为保留资格与愤怒） | 已完成 | 单元测试 48 条；开发服务端 51 项断言（增益数值、真实近战 11 点、无端不索敌、当时口径的离线清账与重新挑衅）；假玩家冒烟 23 项 |
| 十 | 离线/旁观保留挑衅者资格与阶段 1 愤怒，返回后继续攻击；死亡仍清除 | 已完成 | 单元测试 49 条；开发服务端验证旁观 >600 tick 保留 Boss 形态与返回续攻、阶段 1 冻结愤怒续攻、真实致命伤害触发 `AFTER_DEATH` 清账；假玩家冒烟 23 项 |
| 十一 | 无伤声波（60 秒/2 次）、入场 5³/7³ 清场（独立 45 秒冷却）、追击停滞 10 秒后的 30 秒冲刺（速度 V/抗性 IV、禁攻、18 点中 10 穿甲接触、清障与上下坡） | 已完成 | 单元测试 74 条（新增 SonicBarrage 10、DashState 8、ClearArea 4、ClearCooldown 3）；开发服务端实测见本轮提交说明；未做客户端/全量手工回归 |

## 5. 不做的事

- 不为拆分而拆分：小于 40 行、只有一个调用点的逻辑不独立成类。
- 不改变可见行为：拆分前后伤害、阶段阈值、音效次数、粒子数量必须一致。
- 不顺手改数值：数值变更走 SPEC 流程，单独提交。

## 6. 测试覆盖与边界

| 层 | 自动覆盖 | 覆盖不到 |
| --- | --- | --- |
| JUnit（74 条） | `CombatProfile` 10、`AngerLedger` 16、`GazeWatch` 5、`SonicCycle` 5、`AttackBand` 6、`TeleportSearch` 1、`ClassroomPolicy` 6、`SonicBarrage` 10、`DashState` 8、`ClearArea` 4、`ClearCooldown` 3 | 任何 Minecraft 类型；世界边界内外的真实传送；Mixin 与原版 Jigsaw 放置、特定种子的自然村庄频率；实体 tick 对离线/旁观/死亡玩家的分支与 `AFTER_DEATH` 事件接线；实体层的无伤声波/冲刺/清场接线只能靠服务端实测 |
| `smoke` 数据包 | 启动、Mixin 应用、实体注册、summon、口水实体 | 客户端 |
| `smoke` 假玩家（23 项） | 属性表（血量/移速/跟随）、旧羊驼 NBT 忽略、注视冻结日志与背对对照、注视遮挡（墙后不算、拆墙恢复）、注视静止、Boss 形态、阶段 2/3/4 护甲与体型、阶段 2 抗性/速度无限时长、阶段 3 力量无限时长与攻击力 11、阶段 4 增益、开火日志、口水命中生存玩家（掉血）、脱战回血 | 具体伤害/穿甲数值、真实近战 11 点、无端路人不索敌、离线重连、血条/音效/粒子 |

当前 `YaoYongshouEntity` 只做编排，具体行数随改动变化，不写死。冒烟只能证明口水命中并掉血；血量上限、抗性、击退会影响具体数字，穿甲数值仍要手工验（生存玩家 20 护甲下，有穿甲应掉 ≈4.4，无穿甲 ≈1.2）。
