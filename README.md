# 肃静（Hush）

[![build](https://github.com/hwjsldgj/MC_FirstMob/actions/workflows/build.yml/badge.svg)](https://github.com/hwjsldgj/MC_FirstMob/actions/workflows/build.yml) [![](https://img.shields.io/badge/powered_by-dsh-4D6BFE?style=flat-square&logo=deepseek&logoColor=white)](https://github.com/deepseek-ai/deepseek-harness)

[![Releases](https://img.shields.io/github/v/release/hwjsldgj/MC_FirstMob?style=flat-square&label=Releases&include_prereleases)](https://github.com/hwjsldgj/MC_FirstMob/releases) [![status](https://img.shields.io/badge/status-beta-orange?style=flat-square)](#支持的版本) [![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-3C8527?style=flat-square)](#支持的版本) [![Fabric Loader](https://img.shields.io/badge/Fabric%20Loader-0.20.1%2B-DBB15E?style=flat-square)](#支持的版本) [![Fabric API](https://img.shields.io/badge/Fabric%20API-%E2%89%A50.116.17-DBB15E?style=flat-square)](#支持的版本) [![Java](https://img.shields.io/badge/Java-21%2B-ED8B00?style=flat-square)](#支持的版本) [![Environment](https://img.shields.io/badge/Environment-Client%20%2B%20Server-4B5563?style=flat-square)](#支持的版本) [![License](https://img.shields.io/badge/License-All%20Rights%20Reserved-lightgrey?style=flat-square)](LICENSE)

Minecraft **1.21.1 Fabric** 模组：新增生物「姚永寿」。
它长着僵尸的样子，行为却像羊驼——会寻路、会走近、会吐口水；血量越低越难缠，按 80% / 60% / 30% 分成四个战斗阶段，近战、口水与监守者声波逐级强化。

## 支持的版本

| 项目 | 要求 | 说明 |
| --- | --- | --- |
| Minecraft | **1.21.1**（元数据 `>=1.21.1 <1.21.2`） | 只在 1.21.1 开发与验证；1.21.2 起会被元数据拒绝加载，不会装上去才崩 |
| Fabric Loader | **≥ 0.20.1** | 低于此版本会被拒绝加载 |
| Fabric API | **≥ 0.116.17**（开发/测试用 `0.116.17+1.21.1`） | 必须安装 |
| Java | **≥ 21** | |
| 安装位置 | 客户端 + 服务端 | 联机时两端都要放 |

## 快速开始

```mcfunction
/summon hush:yao_yongshou ~ ~ ~
/give @s hush:yao_yongshou_spawn_egg
```

当前版本 **1.0.0-beta.1**（首个公开测试版）。从 [Releases](https://github.com/hwjsldgj/MC_FirstMob/releases) 下载 `hush-1.0.0-beta.1.jar`，或本地构建 `build/libs/hush-1.0.0-beta.1.jar`，放进 `mods/`。刷怪蛋也在创造模式「刷怪蛋」页签里。

> 发布说明：GitHub Releases 中 `1.0.0-beta.1` 的正文是历史累积的原始片段，包含中间阶段的数据与旧口径，请以本 README、[行为规范](docs/SPEC.md) 与 [接口文档](docs/API.md) 的当前内容为准；后续版本将整理面向用户的说明。

## 自然生成：平原村庄教室

- **普通平原村庄**（非僵尸村庄）在自然生成时有 **80%** 概率带一间教室，每个村庄**最多一间**；沙漠、热带草原、雪原、针叶林与僵尸村庄不生成。
- 教室内固定有一只名为「**姚永寿**」的常驻个体，由模板 NBT 写入（`CustomName`、`PersistenceRequired:1b`，无 UUID）；它平时按现有战斗 AI 行动。
- 教室目前用原版平原小房屋 `plains_small_house_1` 作为**占位结构**（复制为 `hush:classroom`，两个 Jigsaw 的池已置空）。你可以用 `/place template hush:classroom` 单独预览；进入游戏制作好真正的教室并导出 NBT 后，直接覆盖 `src/main/resources/data/hush/structure/classroom.nbt` 即可，无需改代码。具体接线与实体要求见 [SPEC §12](docs/SPEC.md#12-生成方式平原村庄教室)。
- 只影响新生成的村庄；已经生成过村庄结构的旧存档不会补发教室。

## 玩法速览

> 血量按最大生命（100 点）的比例计算。阶段按**当前血量**动态取档；Boss 形态在 80% 以下进入，脱战 30 秒后才会退回普通形态。

### 阶段 1：100% → 80%（普通）

- **100 点生命**、护甲 **5**、体型 1 倍，没有 Boss 血条。
- **听觉 / 愤怒**：20 格内玩家弄出真噪音会积累愤怒——大噪音 **+12**；脚步、落地、受击 **+5**（每类 5 秒最多一次）。愤怒 **30** 进入警觉、**100** 激怒。
- **索敌资格**：只有**攻击过姚永寿**或**发出过被它听到的声音**的玩家才会被锁定；没攻击也没出声的路人即使站得更近也不会被索敌（Boss 阶段同样适用）。Boss 阶段听到声音只记录挑衅者资格，不因此积累愤怒。
- **死亡清仇恨**：玩家被击杀后，其愤怒、挑衅者资格、听觉记忆与所有锁定（当前目标、反击、声波、硬锁）立即清零；复活后从 0 开始，不会被旧仇恨继续攻击。
- **离线 / 旁观保留资格**：玩家离线或进入旁观模式时暂停对其锁定与攻击，但**保留挑衅者资格与阶段 1 愤怒**（离线/旁观期间愤怒冻结不衰减）；重新上线或退出旁观后继续攻击，阶段 1 从保留的愤怒继续、Boss 凭资格重新锁定。资格保留到玩家死亡或服务器关闭（仅内存，不写 NBT；区块卸载/重载同样丢失）。
- **攻击**：`[0,5]`近战 **5 点**；`(5,24]` 格吐口水 **3 点**；愤怒满时 `17~24` 格改放声波 **6 点**（全额穿甲）。
- **脱锁**：目标跑出 **24 格**放弃；追击时速度 I。
- **好奇**：冷静时听到声音只转头看声源 40 tick。
- **注视静止**：非战斗时被玩家注视（32 格内、视线夹角 60° 以内、中间没被方块挡住）会停止游走；战斗中不生效。
- **挨打反击**：每次被打最多还手 **3 次**。

### 阶段 2：80% → 60%（Boss）

- 体型 **2 倍**、护甲 **10**，顶部出现「姚永寿」红色血条；获得**抗性提升 I**、速度（均为无限时长的常驻增益，空闲速度 I、追逐速度 II），抗性实际减伤。
- **不因声音积怒**；只从挑衅者中硬锁当前/最近目标，没有任何挑衅者时不索敌；若有离线/旁观中的挑衅者则保留资格并等待其返回（不会在等待期间退回普通形态）。
- **攻击**：`[0,5]`近战 **8 点**；`(5,16]` 格口水 **4 点 + 击退 I**；`(16,32]` 格声波 **8 点**。
- **脱锁**：目标跑出 **32 格**放弃；回 32 格内会重新锁定。

### 阶段 3：60% → 30%（Boss，完全锁定）

- 护甲 **15**，额外获得常驻**力量 I**（无限时长）：攻击力在基础 8 点之上 **+3**，近战实际为 **11 点**。
- **永不因距离脱锁**，始终在上次攻击它的挑衅者或最近挑衅者中锁定目标；无挑衅者时不索敌。
- **攻击**：`[0,5]`近战 **11 点（基础 8 + 力量 I 3；其中 4 点穿甲）**；`(5,16]` 格口水 **5 点（3 点穿甲）+ 击退 II**；`(16,48]`格声波 **10 点**（33~48 格边追边打）。
- 回血到 60% 以上会撤掉力量 I、护甲回到 10。

### 阶段 4：≤30%（Boss，狂暴）

- 护甲 **20**；血条变紫、标题加「（狂暴）」。
- **攻击**：`[0,5]`近战 **13 点（基础 10 + 力量 I 3；其中 5 点穿甲）**；`(5,16]`格口水 **6 点（4 点穿甲）+ 击退 II**；`(16,24]`格随机：**75% 口水 8 点 / 25% 声波 12 点**，均带击退；`(24,64]`格声波 **14 点**。
- **追击**：>64 格只追不打，速度再 +1。
- **额外增益**：每次从 30% 以上跌破 30%，获得抗性 I、生命恢复 II、速度 I、力量 I、伤害吸收 I，持续 **3 分钟**；冷却 **1 分钟**，可重复触发。

### 逐格距离

阶段 1 的两套远程规则按愤怒档位切换，其余阶段按距离直接选攻击方式。完整距离表、穿甲与击退数值见 [SPEC §6 数值总表](docs/SPEC.md#6-数值总表)，这里不再重复。

### 与阶段无关

| 机制 | 表现 |
| --- | --- |
| 外形 | 僵尸模型与贴图；近战命中抬臂抡下 0.5 秒 |
| 同类 | 不互相索敌，口水不伤害同类 |
| 幼年 / 繁殖 / 骑乘 | 没有幼年形态，不能繁殖、喂食、驯服、骑乘，也没有箱子 |
| 常驻 | 不会因玩家跑远被自然清除 |
| 掉落经验 | 玩家击杀掉落 **500 点** |
| 字幕 | 环境音、受伤、死亡、吐口水、蓄力、声波都有「姚永寿：…」字幕 |
| 粒子 | 速度走路拖烟花；近战扬尘；Boss 变身尘团；阶段 4 图腾粒子 |
| 脱战回血 | 玩家 10 秒没造成伤害时挂生命恢复 I，直到满血；非玩家伤害不重置计时 |
| 空闲 | 无目标时与玩家保持距离，>48 格传送到侧前方约 20 格 |

完整规则与验收用例见 [行为规范](docs/SPEC.md)；接口与资源契约见 [接口文档](docs/API.md)。

## 构建

```powershell
$env:JAVA_HOME='D:\pcl\jdk-21'
$env:GRADLE_USER_HOME='D:\pcl\gradle_cache'
.\gradlew.bat build        # 产物 build/libs/hush-1.0.0-beta.1.jar
.\gradlew.bat test         # 纯逻辑单测（阶段表/距离档/教室概率），不需要进入游戏
.\gradlew.bat runClient    # 开发客户端，测试世界 run/saves/新的世界
.\gradlew.bat runServer    # 无头服务端；配合 ci/fake_player_smoke.py 跑假玩家冒烟
```

国内镜像已写进仓库：阿里云 Maven、BMCLAPI、腾讯云 Gradle 发行包。

## 文档

| 文档 | 内容 |
| --- | --- |
| [文档索引](docs/README.md) | 阅读顺序与维护规则 |
| [行为规范](docs/SPEC.md) | 四阶段、索敌、攻击、数值表、验收用例 |
| [接口文档](docs/API.md) | 注册 ID、Java 成员、Mixin、资源契约 |
| [AGENTS](AGENTS.md) | 工程入口：协作铁律、事实来源、命令、代码结构、硬约束速查、验证与 Git/PR |
| [CHANGELOG](CHANGELOG.md) | 版本变更 |
| [巡检 P0](docs/AUDIT-P0.md) | 两项 P0 的根因、修复与待实机复核项 |

## 目录结构

源码树、测试分布与文件职责见 [ARCHITECTURE 的「包结构」](docs/ARCHITECTURE.md#2-包结构)与 [AGENTS §5 代码结构](AGENTS.md#5-代码结构)；这里不再重复，避免多份树各自漂移。

## 已知限制

- 自然生成的教室目前是占位模板：内容为原版平原小房屋 `plains_small_house_1`（两个 Jigsaw 的池改为 `minecraft:empty`）加一只姚永寿，不是实际教室模型；替换 `data/hush/structure/classroom.nbt` 后即可换成自制教室，旧村庄不补发。概率与封顶由代码保证，但若某个村庄没有任何可放下的房屋槽位，命中也不会凭空生成。仍需刷怪蛋或 `/summon` 才能在其他位置单独获得姚永寿。
- 行为侧限制见 [SPEC §11](docs/SPEC.md#11-已知限制)：刷怪蛋单面模型、创造模式免疫伤害、和平难度声波归零、部分穿甲 Mixin 可能冲突、听觉只统计玩家。
- 愤怒与挑衅者资格只保存在实体内存，不写入 NBT：离线、旁观或退出 Boss 期间仍保留并在返回后继续生效；服务器关闭/重启或区块卸载重载后内存清空，需重新攻击或发出被听到的声音才会被重新锁定（旧愤怒同样不保留）。
- 版本按验证范围写死：元数据 `minecraft` 为 `>=1.21.1 <1.21.2`，未验证版本由元数据先拒载；三个 Mixin 的 `required: true` 仅在游戏版本受支持且 Mixin 加载后注入失败时才抛 `InvalidMixinException`。
- 客户端外观全部复用原版资源：`textures/entity/zombie/zombie.png`、`EntityModelLayers.ZOMBIE`、`minecraft:entity.llama.*` / `warden.*` 音效事件。原版一改名就是粉黑格或无声，CI 查不出来。
- 自动化只到服务端：假玩家断言里会切生存挨一发口水，证明「命中且掉血」；具体伤害与穿甲数值、血条/音效/粒子仍需手工或客户端。
- 注视判定按方块碰撞箱算遮挡：隔墙不算，但玻璃、树叶这类有碰撞箱的方块也会挡住；每 5 tick 采样一次，最多晚 0.25 秒才反应。
- 基类已换成 `PathAwareEntity`：没有幼年、繁殖、骑乘与箱子；旧存档里羊驼遗留的 `Tame` / `Variant` 等标签会被忽略，实体本身可直接继续用。
- 击杀掉落固定 **500 点**经验，非 Boss 形态也一样。
- 两项巡检 P0（部分穿甲加回值、阶段 4 再生遮挡脱战再生）已在 `fix/p0-armor-regen` 分支修复；根因与实机复核项见 [docs/AUDIT-P0.md](docs/AUDIT-P0.md)。

## 许可

本模组已发布 `1.0.0-beta.1` 公开测试版，仍处于测试阶段，**保留全部权利**（All Rights Reserved）。作者允许从官方发布页下载并使用未修改的原版构建物；除此之外未授予任何许可，复制、分发、修改、再发布、再许可、商业使用或销售均需作者另行书面授权（法律允许的除外）。后续如改用其他许可协议将另行公布，详见 [LICENSE](LICENSE)。
