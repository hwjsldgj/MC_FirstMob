# 肃静（Hush）

[![build](https://github.com/hwjsldgj/MC_FirstMob/actions/workflows/build.yml/badge.svg)](https://github.com/hwjsldgj/MC_FirstMob/actions/workflows/build.yml) [![](https://img.shields.io/badge/powered_by-dsh-4D6BFE?style=flat-square&logo=deepseek&logoColor=white)](https://github.com/deepseek-ai/deepseek-harness)

[![Releases](https://img.shields.io/github/v/release/hwjsldgj/MC_FirstMob?style=flat-square&label=Releases&include_prereleases)](https://github.com/hwjsldgj/MC_FirstMob/releases) [![status](https://img.shields.io/badge/status-beta-orange?style=flat-square)](#支持的版本) [![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-3C8527?style=flat-square)](#支持的版本) [![Fabric Loader](https://img.shields.io/badge/Fabric%20Loader-0.20.1%2B-DBB15E?style=flat-square)](#支持的版本) [![Fabric API](https://img.shields.io/badge/Fabric%20API-%E2%89%A50.116.17-DBB15E?style=flat-square)](#支持的版本) [![Java](https://img.shields.io/badge/Java-21%2B-ED8B00?style=flat-square)](#支持的版本) [![Environment](https://img.shields.io/badge/Environment-Client%20%2B%20Server-4B5563?style=flat-square)](#支持的版本) [![License](https://img.shields.io/badge/License-All%20Rights%20Reserved-lightgrey?style=flat-square)](LICENSE)

《肃静》是一个 Minecraft 1.21.1 Fabric 模组：主世界会生成名为 **姚永寿** 的生物，它按血量分四个阶段战斗，使用近战、口水、监守者声波；进入 Boss 形态和阶段 4 时会清场，追击停滞时会冲刺，长时间无伤时会进入无伤声波、升级并最终处决玩家。

当前版本：**1.0.0-beta.1**。

## 支持的版本

| 项目 | 要求 |
| --- | --- |
| Minecraft | 1.21.1（`>=1.21.1 <1.21.2`） |
| Fabric Loader | `>=0.20.1` |
| Fabric API | `>=0.116.17+1.21.1` |
| Java | 21 |

## 快速开始

```powershell
# 在仓库根目录（Windows）
$env:JAVA_HOME='D:\pcl\jdk-21'
$env:GRADLE_USER_HOME='D:\pcl\gradle_cache'
.\gradlew.bat build
```

产物是 `build/libs/hush-1.0.0-beta.1.jar`，放进对应实例的 `mods/` 即可。

进入世界后：

- 创造模式「刷怪蛋」页签里有 **姚永寿刷怪蛋**；
- 或使用命令：`/summon hush:yao_yongshou ~ ~ ~`；
- 清理现有实体：`/kill @e[type=hush:yao_yongshou]`。

## 自然生成：平原村庄教室

普通平原村庄的房屋池有 **80%** 概率出现一间教室，每个村庄最多一间；教室模板 `data/hush/structure/classroom.nbt` 里固定有一只姚永寿。僵尸村庄和其他群系不受影响。详见 [SPEC §12](docs/SPEC.md#12-村庄教室生成)。

## 玩法速览

姚永寿最大生命 100，血量阈值决定阶段；Boss 形态体型为普通形态的 2 倍。

| 阶段 | 血量 | 形态 | 护甲 | 近战实际伤害（穿甲） | 口水伤害（穿甲） | 声波伤害 |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | >80% | 普通 | 5 | 5（0） | 3（0） | 6 |
| 2 | ≤80% 且 ≥60% | Boss | 10 | 8（0） | 4（0） | 8 |
| 3 | <60% 且 >30% | Boss | 15 | 11（4） | 5（3） | 10 |
| 4 | ≤30% | Boss | 20 | 13（5） | 6（4） | 14 |

- **阶段 1**：靠声音积累愤怒（0~100）。警觉时吐口水；100 愤怒且目标在 17~24 格时放声波；冷静后收手。挨打会反击，最多还手 3 次。
- **阶段 2~4**：只把挑衅过它的玩家当目标，不靠声音积累愤怒。距离决定近战、口水、声波或随机档；阶段 3/4 不会因距离脱锁。
- **阶段 4**：>16~24 格有 75% 口水（8 点）/25% 声波（12 点）随机档；跌破 30% 时获得 3 分钟增益，冷却 1 分钟。
- **脱战回血**：玩家连续 10 秒没打它且它未满血时，获得生命恢复 I；被打断或满血立即移除。
- **Boss 退回**：连续 30 秒没有可攻击目标才退回普通形态；退回后血量仍低于 80% 时，需要重新获得目标才再次变身。

### 逐格距离

| 阶段 | 近战 | 口水 | 声波 / 随机 | 只追不打 |
| --- | --- | --- | --- | --- |
| 1 | ≤5 格 | 6~24 格 | 17~24 格（愤怒 100） | >24 格脱锁 |
| 2 | ≤5 格 | 6~16 格 | 17~32 格 | >32 格脱锁 |
| 3 | ≤5 格 | 6~16 格 | 17~48 格 | >48 格只追 |
| 4 | ≤5 格 | 6~16 格 | 17~24 格随机；25~64 格声波 | >64 格只追 |

所有阶段 ≤5 格都不生成口水。

### 新增战斗效果

- **无伤声波**：姚永寿锁定玩家后，连续未对该玩家造成实际伤害达到当前阶段阈值（阶段 1/2/3/4 为 **60/50/40/30 秒**；阈值取计时开始时的阶段），下一次开始只放声波并原地站定。声波实际命中 2 次，或目标失效/被主动放弃，退出并清零。
- **无伤声波升级与处决**：激活后连续达到当前阶段升级阈值（阶段 1/2/3/4 为 **50/40/30/20 秒**；取激活时的阶段）仍未造成实际伤害，进入升级：声波伤害逐次翻倍（不设上限），冷却只减半一次。升级后连续 3 次声波未造成伤害，播放“姚永寿：愤怒”占位音效（暂用原版监守者咆哮），下一次冷却结束发射处决声波，用 `hush:yao_judgment` 击杀被锁定的非旁观玩家（含创造模式），死亡提示“XX 被姚永寿制裁了”。
- **主动放弃**：姚永寿主动放弃已锁定的玩家（阶段 1 超出 24 格、冷静收手、反击超时/打完、阶段 1 声波超出 24 格等）时，立即清空目标与无伤声波计时/状态，不会触发无伤声波。
- **入场清场**：进入 Boss 形态时清 5×5×5，进入阶段 4 时清 7×7×7；两种清场各有独立 45 秒冷却。只清可破坏、非流体方块，不掉落物品和容器内容物，不伤实体，不挖脚下支撑块。
- **冲刺**：主动追击当前玩家却连续 10 秒水平位移不到 0.1 格时触发，以 12 格/秒追踪目标，贴地上下 1 格台阶/坡面，清除挡路的可破坏方块。期间获得速度 V、抗性提升 IV 并禁用一切攻击；接触玩家单次结算 18 点伤害（其中 10 点无视护甲），伤害类型 `hush:yao_dash`。碰到目标、目标失效或满 30 秒结束。

## 构建与验证

```powershell
$env:JAVA_HOME='D:\pcl\jdk-21'
$env:GRADLE_USER_HOME='D:\pcl\gradle_cache'
.\gradlew.bat test       # 82 条纯逻辑单测
.\gradlew.bat build      # 构建 jar
.\gradlew.bat runClient  # 启动开发客户端
```

单测不需要启动游戏；画面、音效、真实伤害与世界交互仍需进入游戏验证。服务端冒烟脚本在 `ci/`。

## 文档

- [文档索引](docs/README.md)
- [行为规范](docs/SPEC.md)
- [架构](docs/ARCHITECTURE.md)
- [接口文档](docs/API.md)
- [开发环境](docs/DEV-ENV.md)
- [红线与踩坑](docs/PITFALLS.md)
- [工程约定](AGENTS.md)

## 目录结构

```text
src/main/java/com/example/hush/
  Hush.java                入口、注册、死亡事件
  combat/                  纯数值/几何/状态机（含 SonicBarrage、DashState、ArmorPiercing）
  entity/                  姚永寿、口水、伤害源、传送搜索、Goal
  hearing/                 愤怒与挑衅者账本
  mixin/                   护甲穿甲、音效补充、村庄教室
  registry/                实体、物品、音效
  spawn/                   村庄教室策略与模板
  visual/                  Boss 血条与粒子
src/main/resources/        数据包、语言、模型、贴图、音效、模板
src/test/java/             82 条 JUnit 测试
```

## 已知限制

- 无伤声波的计时、升级、处决次数、冲刺状态、两种清场冷却和挑衅者资格都只保存在内存中，不写 NBT；实体卸载/重载或服务器重启后会清空。
- 部分穿甲通过 Mixin 修改原版护甲结算；与同样修改 `LivingEntity#applyArmorToDamage` 的模组可能冲突。
- 声波沿用 `minecraft:sonic_boom`，和平难度下伤害为 0；冲刺清障不铺桥、不填坑、不清流体。
- 旧存档里的羊驼遗留标签会被忽略，实体本身可以继续使用。

## 许可

本项目保留全部权利（All Rights Reserved）。详见 [LICENSE](LICENSE)。
