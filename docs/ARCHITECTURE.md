# 架构

## 1. 原则

- **规则和 Minecraft 解耦**：数值表、距离档、状态机（无伤声波、冲刺、穿甲、清场冷却等）放在 `combat/` 等纯 Java 类里，可直接用 JUnit 验证。
- **实体只做薄接线**：`YaoYongshouEntity` 负责读世界/目标、调用纯逻辑、播放音效和粒子、写 NBT 中少量状态。
- **数值单一来源**：阶段、攻击、距离等数值在 `CombatProfile`；改数值先改 SPEC，再改 `CombatProfile` 和测试。
- **状态少而明确**：可持久化的只有 Boss 形态标记；战斗临时状态都在内存，不写 NBT。

## 2. 包结构

```text
com.example.hush
├── Hush.java                入口、注册、AFTER_DEATH 清账
├── combat/                  纯 Java 规则
│   ├── CombatProfile        阶段数值、距离、攻击力/穿甲/击退表
│   ├── AttackBand           距离 → 攻击档
│   ├── SonicCycle           声波 34/160 tick 节拍（可改 80 tick 间隔）
│   ├── SonicBarrage         无伤声波：计时、升级、处决
│   ├── DashState            冲刺停滞窗口与 600 tick 上限
│   ├── ClearArea/ClearCooldown  入场清场几何与独立冷却
│   ├── ArmorPiercing        部分穿甲数值拆分
│   └── GazeWatch            注视角度/距离判定
├── entity/
│   ├── YaoYongshouEntity    主实体：阶段、AI、听/怒、攻击、清场、冲刺接线
│   ├── YaoYongshouSpitEntity 口水弹体
│   ├── YaoArmorPiercingDamageSource / YaoJudgmentDamageSource 伤害源
│   ├── TeleportSearch       传送落点搜索
│   └── goal/                近战、远程、散步、注视等 Goal
├── hearing/AngerLedger      愤怒、挑衅者、听觉配对与限频
├── mixin/                   护甲穿甲、音效补充、村庄教室
├── spawn/                   ClassroomPolicy、ClassroomStructure
├── registry/                ModEntities、ModItems、ModSounds
└── visual/                  BossBarView、EntityParticles
```

客户端代码在 `src/client/java/com/example/hush/client/`；资源在 `src/main/resources/`；测试在 `src/test/java/`。

## 3. 状态归属

| 状态 | 持有者 | 是否写 NBT |
| --- | --- | --- |
| 阶段、护甲、攻击力、Boss 形态/休眠 | 实体；数值来自 `CombatProfile` | 只存 `BossForm`、`BossFormDormant` |
| 愤怒、挑衅者、听觉/限频记忆 | `AngerLedger` | 否 |
| 无伤声波计时、升级、命中/未命中、处决 | `SonicBarrage` | 否 |
| 声波节拍 | `SonicCycle`（阶段 1 与 Boss 各一个） | 否 |
| 冲刺窗口、时长、目标 | `DashState` + 实体 | 否 |
| 清场冷却 | `ClearCooldown` | 否 |
| 传送重试、Boss 血条、动画 | 实体 / `visual/` | 仅原版实体数据 |

## 4. 战斗数据流

1. `tick()` 先推进振动与形态；死亡/客户端直接返回。
2. `forgetInvalidPlayers` / `decayAnger` 维护账本与失效引用。
3. 冲刺中：`travel()` 负责移动、清障、接触伤害；`tick` 推进时长与结束。
4. 未冲刺：`updateSonicBarrageClock` 推进无伤声波；Boss 走 `updateBossCombat`，阶段 1 走 `tickNonBossCombat`。
5. 所有对玩家的实际伤害出口（近战、口水、声波、冲刺接触）调用 `onDealtDamageToPlayer(..., sonic)`，统一重置/计数无伤声波。
6. 进入 Boss/阶段 4 时触发清场；冲刺触发时打断两个声波节拍。

## 5. 纯逻辑与测试边界

- 可单测：`CombatProfile`、`AttackBand`、`SonicCycle`、`SonicBarrage`、`DashState`、`ClearArea`、`ClearCooldown`、`ArmorPiercing`、`GazeWatch`、`AngerLedger`、`ClassroomPolicy`、`TeleportSearch`。
- JUnit 不启动 Minecraft，不验证真实世界、实体 tick 顺序、Mixin 注入后的护甲结算、客户端渲染和网络同步；这些需要服务端冒烟或进游戏验证。
- 测试分布与数量见 [DEV-ENV §4](DEV-ENV.md#4-测试与冒烟)。

## 6. 扩展点

- 新攻击/阶段数值：先改 [SPEC](SPEC.md) 与 `CombatProfile`，再补 `CombatProfileTest`/`AttackBandTest`。
- 新纯状态机：放 `combat/` 或独立纯 Java 包，提供最小方法并补测试，再由实体调用。
- 新资源/注册：按 [API](API.md) 的 ID 与路径约定添加；语言键中英文成对。
- 新 Mixin：保持单一职责，先确认目标方法签名；不要同时改原版资源池文件。
