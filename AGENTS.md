# AGENTS.md

这是 AI/协作者入口；文档地图见 `docs/README.md`，行为与数值看 `docs/SPEC.md`，本文件是工程约定。

## 四条规则

1. 回答简短：先说改了什么、怎么验证。
2. 不清楚先问：目标、规则或范围有歧义，先提问。
3. 启动游戏前先说明：先写目的（不超过 15 字）。
4. 少说术语：说清楚“改了什么、玩家会看到什么”。

## 项目速览

- `hush`（肃静），Minecraft 1.21.1 Fabric，Java 21，版本 `1.0.0-beta.1`。
- 主实体 `hush:yao_yongshou`（姚永寿）；口水 `hush:yao_spit`；刷怪蛋 `hush:yao_yongshou_spawn_egg`。
- 行为、数值和验收以 `docs/SPEC.md` 为准；接口、资源 ID 以 `docs/API.md` 和代码为准；架构见 `docs/ARCHITECTURE.md`；环境和命令见 `docs/DEV-ENV.md`；原因与踩坑见 `docs/PITFALLS.md`。
- 纯逻辑测试 **82 条 / 12 个类**；画面、音效、真实世界交互必须进游戏验证。

## 常用命令

```powershell
cd D:\pcl\FirstMob
$env:JAVA_HOME='D:\pcl\jdk-21'
$env:GRADLE_USER_HOME='D:\pcl\gradle_cache'
.\gradlew.bat test        # 纯逻辑单测 82 条
.\gradlew.bat build       # 产物 build/libs/hush-1.0.0-beta.1.jar
.\gradlew.bat runClient   # 启动开发客户端
python ci\changelog.py new docs "说明"   # 写变更片段
```

构建、测试和提交流程以仓库工作流与 CI 为准，不在这里重复。

## 代码结构

| 目录 | 职责 |
| --- | --- |
| `Hush.java` | 入口、注册、死亡事件 |
| `combat/` | 纯数值、几何、状态机：`CombatProfile`、`AttackBand`、`SonicCycle`、`SonicBarrage`、`DashState`、`ClearArea`、`ClearCooldown`、`ArmorPiercing`、`GazeWatch` |
| `entity/` | `YaoYongshouEntity`、口水、伤害源、传送搜索、Goal |
| `hearing/` | `AngerLedger`：愤怒、挑衅者、听觉记忆 |
| `mixin/` | 穿甲、音效补充、村庄教室 |
| `spawn/` | 教室概率与模板 |
| `visual/`、`registry/` | 血条/粒子、实体/物品/音效注册 |
| `src/main/resources/`、`src/client/java/`、`src/test/java/` | 数据与资源、客户端、测试 |

## 关键约束

- 同类不接受目标，口水不伤同类；阶段 2+ 只从挑衅者中选目标。
- 战斗数值在 `CombatProfile`；阶段 3/4 近战读最终攻击力（5/8/11/13）。
- 穿甲只走 `YaoArmorPiercingDamageSource` + `LivingEntityArmorMixin`，不能拆两次 `damage()`。
- 清场只在进入 Boss（5³）与进入阶段 4（7³）触发，两种独立 900 tick 冷却；只清可破坏非流体方块且不掉落。
- 冲刺停滞窗口 200 tick（<0.1 格）、速度 0.6 格/tick、最长 600 tick；接触 18 点中 10 点穿甲；目标 UUID 变化清空窗口。
- 无伤声波开始阈值按计时开始阶段：阶段 1/2/3/4 为 60/50/40/30 秒；升级阈值按激活阶段 50/40/30/20 秒；主动放弃目标立即清零。
- 升级后声波伤害逐次翻倍、冷却只减半一次；3 次未命中后下一次冷却处决（`hush:yao_judgment`，含创造模式，旁观不是目标）。
- 不要把离线/旁观玩家清出账本；死亡必须即时清除挑衅者资格与目标。
