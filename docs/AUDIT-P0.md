# 巡检 P0 问题（已修复，待游戏内复核）

记录日期：2026-12-21。上一轮仅登记；本轮在 `fix/p0-armor-regen` 分支修复。下列数值与效果时序仍须按验收项在真实游戏中复核，JUnit 只保护纯逻辑边界。

## P0-1 部分穿甲的加回值被错误封顶

- 位置：`LivingEntityArmorMixin#hush$addPiercingBack` 的 `RETURN` 注入读取的回调参数 `amount`。
- 原因：原版 `LivingEntity#applyArmorToDamage` 会用护甲结算后的结果覆盖同一局部变量；Mixin 返回点参数正是该归约值，而不是原始伤害。当前代码再对它取 `min(piercing, amount)`，于是穿甲加回被压低。
- 影响：无甲时阶段 3 口水（5 点、穿甲 3）实际只结算 4 点，阶段 4 口水（6 点、穿甲 4）只结算 4 点；有护甲时阶段 3/4 近战与口水还会继续少算。
- 修复：`LivingEntityArmorMixin` 在 `HEAD` 按原始总伤害计算并保存有效穿甲，`RETURN` 原样加回保存在 Mixin 字段中的值，不再读取被护甲归约后的回调 `amount`；计算抽到纯逻辑 `ArmorPiercing`，`ArmorPiercingTest` 覆盖无甲、有甲、全额穿甲与非法值边界。
- 验收：仍需用真实游戏内伤害验证各阶段穿甲值；JUnit 只保护数值拆分，冒烟只证明命中掉血，均不能替代实机数值验证。

## P0-2 阶段 4 再生 II 可能把脱战再生 I 永久留在战斗中

- 位置：`YaoYongshouEntity#updateOutOfCombatRegen`、`#clearOutOfCombatRegen`、`#applyPhase4Buffs`。
- 原因：脱战再生 I 是无限效果；玩家把血量从 >30% 打到 ≤30% 时，阶段 4 增益添加更强但限时的再生 II，原版会把无限再生 I 存入 `hiddenEffect`。挨打清理只清布尔标志，当前可见效果是再生 II 时不会删除它；三分钟后隐藏的无限再生 I 恢复，但标志已丢失，后续挨打无法清除。
- 影响：可能违反脱战回血只应在 200 tick 无玩家伤害时生效的约束。
- 修复：`applyPhase4Buffs` 在添加再生 II 之前先调用 `clearOutOfCombatRegen()`，收回本机制挂着的无限再生 I 并清标志；阶段 4 的限时 II 不会再把它藏入 `hiddenEffect`，受伤后也不会留下无主的无限 I。原本未开启脱战再生时该清理无操作；II 到期后只有再次满足 200 tick 脱战且未满血才重新挂 I。
- 验收：需在真实游戏中分别验证脱战再生已开启/未开启、阶段 4 触发、期间受伤与 180 秒到期后的效果所有权；冒烟新增一项回归，先确认真实脱战再生 I 已生效，再检查跌破 30% 后可见层为限时再生 II 且实体 NBT 无 `hidden_effect`；完整受伤/到期时序仍须手工复核。

最终回归结果在对应 PR 中记录。
