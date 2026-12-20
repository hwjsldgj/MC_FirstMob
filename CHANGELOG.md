# 更新日志

## 未发布

（发版时由 `ci/changelog.py release` 冻结，平时只写 `changelog.d/` 片段。）

## 1.0.0-beta.1 · 2026-12-20

### 新增

- **挑衅者索敌规则（新要求）**：新增「挑衅者资格」——只有攻击过姚永寿（造成有效伤害）或发出过被它听到声音（20 格内振动/音效补充，沿用遮挡与死亡/旁观过滤）的玩家才会被索敌。阶段 1 仍只由愤怒/受击反击产生目标；阶段 2+ 仍不因声音积累愤怒、好奇或声波，但会把发声者登记为挑衅者（`markProvoker`），`resolveBossTarget` 改为只在挑衅者中选（阶段 3/4 优先上次攻击者，其次当前/最近挑衅者；阶段 2 超 32 格脱锁），不再回退到任意 `nearestPlayer()`；无可用挑衅者时不立即索敌；若存在离线/旁观暂离的挑衅者（资格保留、等待返回）则保持 Boss 形态并暂停退回计时，否则按既有 600 tick 无目标规则退回。资格不随愤怒衰减；离线、旁观或 `clearHearing()` 退出 Boss 都保留，只有玩家死亡（`AFTER_DEATH`）或服务器关闭才清除。调试日志新增 `PROVOKE sound vibration/attack`、`HEARING forget`、`HATE clear invalid target/lockTarget`。`AngerLedgerTest` 新增 3 条并更新相关断言（挑衅者不依赖愤怒且不随衰减、离线/旁观冻结衰减并保留资格、`clearHearing` 清愤怒与小噪音但保留资格、死亡/无效清理），最终单测总数 49 条 / 7 个类
- **平原村庄教室**：普通平原村庄在自然生成时有 **80%** 概率生成一间 `hush:classroom`，每个村庄最多一间；只走 `minecraft:village/plains/houses` 主池，僵尸村庄与沙漠/热带草原/雪原/针叶林村庄不受影响。实现方式为 `VillageClassroomMixin` 重定向原版 `StructurePoolGenerator#generatePiece` 的主池选取，按村庄只掷一次 `nextInt(100)`，命中后把教室放到候选首位并交给原版碰撞逻辑尝试，确认教室进入 `children` 后不再提供；**不覆盖原版 `houses.json`**。纯逻辑 `ClassroomPolicy`（`CHANCE_PERCENT = 80`、`ROLL_BOUND = 100`）新增 `ClassroomPolicyTest` 6 条（概率恰为 80/100、边界、只掷一次、建成后不再提供），使单测总数达到 45 条 / 7 个类
- **占位教室模板** `data/hush/structure/classroom.nbt`：以原版 `minecraft:village/plains/houses/plains_small_house_1`（7×7×7）为底复制，把 `building_entrance`（`[0,0,3]`）与 `bottom`（`[3,0,3]`）两个 Jigsaw 的 `pool` 改为 `minecraft:empty`（不再向外接子部件，也不会顺带生成村民），并在室内 `(3.5, 1.0, 3.5)` 写入一只 `hush:yao_yongshou`：`CustomName = {"text":"姚永寿"}`、`CustomNameVisible:1b`、`PersistenceRequired:1b`、`Health:100.0f`、无 UUID、不使用刷怪笼。用户之后制作并导出真实教室 NBT 后直接覆盖该文件即可，无需改代码、模板 ID 或房屋池；本次没有制作实际教室模型。开发中曾用 `plains_library_1`（11×10×17）占位，实测 74 个平原村庄只有 21 间真正落下（命中后常放不下），故换成小房屋占位
- **本地验证（1.21.1 开发服务端，种子 `hushclassroom`，`-Dhush.debug=true`）**：`/place template hush:classroom` 生成恰好一只姚永寿，`CustomName` 为「姚永寿」、`PersistenceRequired:1b`、`Health:100.0f`，卸载区块保存后重进仍在。用 `/locate structure minecraft:village_plains` 触发生成并解析区域文件：74 个普通平原村庄中 64 个含恰好一间 `hush:classroom`（86.5%，固定 80% 的有限样本波动；调试日志 74 次判定 = 64 generate + 10 skip，64 次命中全部落下），没有任何村庄超过一间；第一轮普通候选采样里的 23 个雪原、6 个针叶林、1 个热带草原村庄均为 0 间。对含教室的村庄强制加载教室包围盒覆盖的两个区块后，教室包围盒内恰好一只姚永寿，位置 `(-350.61, 68.0, 3289.17)` 在教室 `[-355,67,3285]..[-349,73,3291]` 内

### 修复

- **离线/旁观保留挑衅者资格，返回后继续攻击；死亡仍清除**：`forgetInvalidPlayers` 不再把离线/旁观玩家交给 `retainPlayers` 清除，而是只对在线死亡者兜底；账本保留 `anger`/`provokers`/听觉记忆，实体级仍清当前目标、`revengeMode`/攻击者、`sonicTarget`、阶段 3/4 `lockTarget`、Boss 声波节拍与寻路（只暂停攻击，不丢资格）。`AngerLedger.decayIfDue(..., active)` 只衰减在线、存活且非旁观玩家，离线/旁观愤怒冻结原值；返回后阶段 1 从保留的愤怒继续（36 愤怒离线 8 秒后仍会重新锁定），Boss 凭保留的挑衅者资格立即重新攻击。`clearHearing()` 退出 Boss 不再清 `provokers`；`hasPendingProvoker()` 让 Boss 在只有离线/旁观挑衅者时暂停 600 tick 退回计时（旁观 32 秒仍保持 BossForm=1，退出旁观立即续攻）。死亡新增 Fabric `ServerLivingEntityEvents.AFTER_DEATH` → `forgetPlayerOnDeath(UUID)` 即时清空该玩家全部账本与实体引用（覆盖死亡后立即断开；致命 `/damage ... minecraft:generic_kill` 日志出现 `HEARING forget`）；Carpet 假玩家 `/kill` 直接断开不触发 `onDeath`，可用于模拟纯离线，离线重连后无需新 PROVOKE 即先于加入噪声出现 `SHOOT`/`BOSS sonic`。资格与愤怒仅内存保存，不写 NBT，服务器关闭即清空。同步更新 `AngerLedgerTest`（16 条，总数 49）与 SPEC/API/README/AGENTS
- **阶段 2/3 常驻增益未正常生效**：① 力量 I 只改了 `Attack Damage` 属性，`tryAttack` 却直接用表值 `CombatProfile.meleeDamage()` 结算，实际近战一直按 8/10 而不是 11/13；现在近战读取最终 `GENERIC_ATTACK_DAMAGE`，阶段 3/4 常驻力量 I 真实 +3。② `updateFormAttributes` 原先拿被力量修饰的最终属性值与基础值比较，阶段 3+ 每 tick 误判重设并刷 `FORM` 日志；改为比较 `getBaseValue()`，回归 1.2 秒内 0 条 `FORM`。③ `ensureInfiniteEffect` 返回 `addStatusEffect` 的真实结果，避免效果未加上却标记为已持有。实测阶段 2 `resistance`/`speed` 均无限时长，原始 20 伤害经护甲 10 与抗性 I 实际只掉 14.72；阶段 3 `strength` I 无限、攻击力最终 11（基础 8）、对无甲生存假玩家一次近战 20→9；`fake_player_smoke.py` 增补阶段 2/3 增益断言（19→23 项）
- **玩家死亡后仇恨不消失**：阶段 1 的愤怒账本原先只在每 20 tick 衰减时移除「不在线」玩家，死亡玩家的 `anger` 条目会保留到复活后同一 UUID 重新成为存活玩家，旧愤怒（≥30 警觉、≥90 声波）立刻恢复。现在死亡由 Fabric `ServerLivingEntityEvents.AFTER_DEATH` 触发所有已加载姚永寿的 `forgetPlayerOnDeath(uuid)`，即时移除该玩家的 `anger`、`provokers`、`lastGameEvent`/`lastSupplement`/`lastWalk`/`lastJump`/`lastHurt` 并清空当前目标、反击/攻击者、`sonicTarget`、`lockTarget`、声波节拍与寻路；`forgetInvalidPlayers` 只对在线已死亡者兜底，离线/旁观按后续规则保留资格（见上条）。`AngerLedgerTest` 覆盖死亡清理；致命 `/damage ... minecraft:generic_kill` 实测出现 `HEARING forget entries=1 remaining=[]` 与 `HATE clear invalid target`，复活后从 0 重新累计
- 阶段 2/3/4 的距离档改为连续覆盖：阶段 2/3 为 `(5,16]` 口水、`(16,32]` / `(16,48]` 声波，阶段 4 为 `(5,16]` 口水、`(16,24]` 随机、`(24,64]` 声波；消除 16~17、24~25 格的“站桩不打”死区。`AttackBandTest` 增加 16.1/24.1 边界用例（5 → 6 条，单测总数 39）
- 空闲传送落点增加 `WorldBorder` 校验：3×3 足迹必须完整在边界内，越界就跳过并继续采样/fallback；新增 `TeleportSearchTest`（3×3 足迹边界 1 条）
- 冒烟测试下载的 Carpet 固定为 1.4.147（`f2mvlGrg`）并校验 SHA-512，避免上游最新版漂移
- 致命伤结算后不再继续锁定或吐口水：`damage()` 在 `super.damage()` 返回后检查 `isAlive()`，`setTarget()` 对已死亡/已移除实体只允许清空目标
- 首次锁定只在真正发射口水后写冷却：5 格内只近战，不再白占 34 tick 口水冷却；`shootAt()` 内部改为可返回“是否真的发射”
- 穿甲值按本次伤害封顶，并对负值/非有限值兜底，避免 `piercing > amount` 时把总伤害抬高
- Boss 形态的抗性/力量只移除本机制持有的无限 I 级效果，不误删外部施加的有限时长或更高增幅效果
- changelog.py 二次发版不再把「未发布」占位提示带进版本小节；release 校验版本号/日期并拒绝重复版本；片段续行、小节内分段空行与标题后空行不再被丢弃
- 同步文档：DEV-ENV §10 修正 tag 说明范围与片段命名、补 `release` 校验说明；`docs/README` 把 CHANGELOG 标为发版人看的生成物
- smoke 注视用例改为轮询日志安静/出现，并按 `[Yao#id]` 锁定被测实体，消除固定 sleep 与残留实体造成的时序抖动（背对、墙后、拆墙三处）

### 调整

- 模组显示名称统一为「肃静（Hush）」：`fabric.mod.json` 的 `name` 与 README 标题去掉「· 姚永寿」副标题，`docs/API.md` 补英文名 `Hush`；生物名「姚永寿」、实体/物品/资源 ID、Mod ID `hush` 与 Java 包名保持不变
- 注视静止加方块遮挡：玩家眼睛到实体眼睛中间有方块碰撞箱时不算注视（隔墙不再让它停下）；判定改为每 5 tick 采样一次，最多 0.25 秒延迟

- 许可协议由 CC0-1.0 改为「保留全部权利」（All Rights Reserved）：开发阶段不授予任何使用许可，正式发布后再公布正式协议；`fabric.mod.json` 的 `license` 同步为 `All-Rights-Reserved`

- 非 Boss 形态且未进入战斗时，被玩家注视（32 格内、视线夹角 ≤60°）会停止移动；战斗中不生效，攻击与注视机制不变

### 工程

- 实体基类由 `LlamaEntity` 换成 `PathAwareEntity`（阶段五）：保留 `RangedAttackMob` 吐口水，属性表照抄羊驼（移速 0.175、跟随 40、台阶 1、落地 6、摔伤 ×0.5）；去掉幼年/繁殖/骑乘/箱子语义，旧存档里的羊驼标签被忽略；冒烟新增属性表与旧 NBT 两项断言（17 → 19）

- SPEC 第 12 节定案：生成方式选「结构生成」（暂定 `hush:shrine`，数据包提供），保持 `SpawnGroup.MISC` 与 `setPersistent()`；本版仍只支持刷怪蛋与 `/summon`
- `fabric.mod.json` 的 `minecraft` 依赖由 `~1.21.1` 收紧为 `>=1.21.1 <1.21.2`：只在 1.21.1 验证过，1.21.2+ 会在加载阶段被拒绝，而不是装上去才发现 Mixin 崩
- 构建不再写死 JDK 路径：`gradle.properties` 移除 `org.gradle.java.home`，本地与 CI 统一用 `JAVA_HOME` 选择 JDK 21
- 阶段数值集中到 `com.example.hush.combat.CombatProfile`，实体与 `ModEntities` 改为查表；新增 JUnit 5 单测（`CombatProfileTest`，9 条）
- 诊断日志默认关闭，排查时用 `-Dhush.debug=true` 打开
- `fabric.mod.json` 的 Fabric API 依赖补上最低版本 `>=0.116.17`
- 忽略 `desktop.ini`，移除历史 `javap` 转储 `se.txt`
- 新增 GitHub Actions 工作流（`.github/workflows/build.yml`）：PR 与 `main` 推送都跑 `build`（含单测）并上传 jar；合并 `main` 一律走 PR
- `main` 规则集新增必需状态检查 `build`（`strict=false`）：PR 的 CI 未通过时无法合并
- 实体职责拆分：AI 目标移到 `entity/goal`（6 个文件）、愤怒与听觉计数移到 `hearing/AngerLedger`、粒子移到 `visual/EntityParticles`；`YaoYongshouEntity` 由 1990 行降到 1751 行，行为不变
- 口水改用自有实体类型 `hush:yao_spit`（原复用 `minecraft:llama_spit`），渲染仍用原版 `LlamaSpitEntityRenderer`；影响与迁移见 `docs/BREAKING.md`
- 新增 `AngerLedgerTest`（12 例）：愤怒上限、衰减间隔、配对窗口、限频、离线清理；单测总数 21
- 修复：离线玩家的愤怒与听觉时间戳不再在长跑服务器上无限增长（每 20 tick 衰减时清理）
- CI 增加资源校验（JSON 语法 + `zh_cn`/`en_us` 键成对）、`timeout-minutes`、失败时上传测试报告
- CI 新增 `smoke` job：无头 `runServer` + `ci/smoke-datapack` 启动后 summon 实体，断言 Mixin 与实体注册在加载期无错；日志作为 artifact 上传
- `smoke` 优化：`HUSH_SMOKE_DONE` 出现后由 `ci/rcon_stop.py` 经 RCON 优雅停服（3m19s → 1m07s），超时降为 150 秒兜底；失败时输出日志尾部；仅改 `docs/**` 或 `*.md` 的 PR 自动跳过冒烟
- 构建配置减法：移除无发布目标的 `maven-publish` 插件与空 `publishing` 块；Java 版本只由 `options.release = 21` 一处声明
- 代码清理：删除 `YaoYongshouEntity` 两处悬空 Javadoc（无声明可挂）；`ModEntities` 私有构造器移到类末尾，注册 ID 统一走 `Hush.id(...)`
- `.gitattributes` 为 `*.py` 固定 LF：避免 Windows 检出后 shebang 变成 `bad interpreter`
- CI：全部 action 按 commit SHA 固定，`runs-on` 改用 `ubuntu-24.04`，新增 `.github/dependabot.yml` 每周升级 action
- 文档：`ARCHITECTURE` 不再写死实体行数（绝对值会随改动失效）
- 开启 Gradle 构建缓存（`org.gradle.caching=true`）：本地重复构建直接复用，CI 的 `smoke` job 可从 `setup-gradle` 缓存命中编译产物
- CI 把三个 Loom 端点覆盖参数抽成 workflow 级 `LOOM_ARGS`，`build` 与 `smoke` 共用；`hush-jar` artifact 排除 `-sources.jar`
- 拆分第二步：声波节拍抽成 `combat/SonicCycle`（蓄力 34 tick / 间隔 160 tick，Boss 与阶段 1 各一个实例），传送落点搜索抽成 `entity/TeleportSearch`；实体减约 50 行，行为不变；新增 `SonicCycleTest`（5 例），单测总数 31
- 拆分第三步：BOSS 阶段的「距离 → 攻击档」抽成 `combat/AttackBand`（`MELEE` / `SPIT` / `RANDOM` / `SONIC` / `CHASE_ONLY`），实体只负责执行；`CombatProfile` 补 `MELEE_RANGE = 5`，删掉四个只给这条分支用的距离换算方法；实体再减约 30 行；新增 `AttackBandTest`（5 例），单测总数 36
- 拆分第四步：Boss 血条抽成 `visual/BossBarView`（追踪/隐藏/清空、10 tick 节流、阶段 4 紫色「（狂暴）」），实体只传「是否显示 / 血量比例 / 阶段」；实体再减约 25 行，行为不变；单测仍 36 条（纯表现类，无新增可测逻辑）
- 冒烟测试升级：用 Carpet（`ci/fetch_carpet.py` 从 Modrinth 拉 1.21.1 构建，仅测试环境）的 `/player` 造真玩家，`ci/fake_player_smoke.py` 逐项断言注视静止、Boss 形态、阶段 2/3/4 的护甲与体型、阶段 4 增益、吐口水、脱战回血；13 项断言全过；报告 `build/smoke-report.txt`（含 `[Hush]` 调试行与命令回放）作为 artifact；`HUSH_DEBUG=1` 让 `build.gradle` 给服务端 JVM 传 `-Dhush.debug=true`；新增 `ci/rcon.py`、`ci/rcon_cmd.py`（支持 `--file` 批量命令）
- 同步文档：单测 36 条 / 5 个类、假玩家冒烟 12 项断言；README、API、COUPLING、ARCHITECTURE 补齐版本区间、客户端资源复用、穿甲无自动覆盖等边界
- 注视冻结分支每 20 tick 打一条 `GAZE freeze` 调试日志（仅 `-Dhush.debug=true`），供冒烟测试做可观测证据
- 假玩家冒烟：注视断言改为对照组——看住时日志必须出现 `GAZE freeze`，背对时必须消失；旧版只量 4 秒位移，怪本来就常常站着不动，判定坏掉也能骗过（增加至 14 项断言）
- 假玩家冒烟再补两项：在玩家与实体之间 `fill` 一堵墙，断言墙后注视不打 `GAZE`；拆墙后断言恢复；断言数 15 → 17
- 拆分第七步：战斗相关常数（脱锁距离、口水冷却、反击上限/超时、脱战回血、变身退回、阶段 4 增益）并入 `CombatProfile`；顺带修正 `giveUpRange(1)` 由 32 为 24（与 SPEC 的阶段 1 脱锁距离一致，实际只被 Boss 阶段调用）；新增 `timingConstants` 单测，总数 37
- 新增 weekly-tag 工作流：每周一 08:00（Asia/Shanghai）自动打 v<version>-<yyyymmdd> tag，build 未绿或自上个 tag 起只有文档改动时跳过
- weekly-tag 改用 env 传参、无 tag 时从首个提交起算说明范围并补 version 缺失保护
- weekly-tag 打 tag 后自动构建 jar 并发布同名 Release；构建失败只在正文注明、不上传附件
- 发布 1.0.0-beta.1 首个公开测试版：版本号升至 1.0.0-beta.1，README、AGENTS、DEV-ENV、LICENSE 同步版本、安装包名、测试状态与许可说明；Releases 徽章纳入预发布版本并改为 beta 状态

### 文档

- 压缩 `AGENTS.md` 至 100 行并改为纯索引：删去与 SPEC §6、§10 重复的数值与回归清单，单测分布改为指向 DEV-ENV §4，事实来源按「★ 必读 / 按需」分级，补上提交前四项自检、首次构建提示与单测子集命令；顶部加核对日期与版本锚点；「改动 → 同步」映射表移入 `docs/README.md` 作为唯一一份，`AGENTS.md` 只留指针
- 清理 `AGENTS.md` 的解释性括注与元信息（“本页只做入口与速查”、核对日期、“唯一一份”、“★”图例等），只留可执行指令与项目事实；命令、路径、数字、约束与 P-编号引用均未变
- `docs/PITFALLS.md` 的 54 条加稳定 ID（`P1-01`…`P7-05`，含分组图例），`AGENTS.md` 第 6 节 13 条红线改按 ID 引用；新增条目追加到所属分组末尾，不重排既有编号
- `docs/DEV-ENV.md` 新增 §9「常见失败与排查」：构建解析失败、`JAVA_HOME` 与 JDK 版本、Gradle 锁冲突、`InvalidMixinException`、粉黑格/无声、冒烟 PASS 不足、`gh` 未登录与 ruleset 拒绝
- `docs/README.md` 索引加 ★ 必读标记，PITFALLS 条目说明补 ID 形态；`README.md` 的「AGENTS §6 代码结构」链接改指 §5
- 按固定 10 节结构重写 `AGENTS.md`：项目与必读 → 协作铁律 → 事实来源 → 项目速览 → 常用命令 → 代码结构（目录 → 职责 + 依赖方向）→ 硬约束速查 13 条 → 验证流程（含最小回归集与无法验证项）→ Git/PR 约定 → 文档维护映射；README 与 `docs/README.md` 的引用同步到新章节锚点
- 重排并精简 `AGENTS.md`：先合并原「不变量」25 条与「踩过的坑」26 条中的重复项，按索敌、伤害、阶段属性、听觉、注视传送、表现资源、村庄教室七组归类；再压缩为「协作铁律 → 事实来源 → 项目速览 → 常用命令 → 代码结构与测试 → 硬约束速查 → 验证 → Git/PR → 文档维护 → 已知限制」的入口页
- 细节迁出到新文档：`docs/PITFALLS.md`（硬约束与踩坑全量 54 条，含原因与验收编号）、`docs/DEV-ENV.md`（JDK/缓存/镜像、两套游戏目录、冒烟复现、`gh` 与 CI 配置）；`docs/README.md` 索引与阅读顺序、`README.md` 文档表与代码结构链接同步更新
- 在 `AGENTS.md` 顶部新增「协作铁律」：输出简练、歧义立即提问不猜测、不擅自扩大范围、启动游戏前说明、验证后再提交
- 并入工作区根 `D:\pcl\AGENTS.md` 的宿主事实（JDK 21.0.13.0.2、`gradle_cache`、run 与 PCL 实例两套游戏目录、镜像与 `gh` 环境、隐私边界、PCL 根目录布局），删除该文件中过时内容后改为指路存根；同时修正单测 49 条 / 7 个类、冒烟 23 项断言（CI 门槛 ≥19）、提交前缀含 `ci:`、ruleset 核对日期
- 同步平原村庄教室：SPEC 重写 §12 并新增 §10.1 验收（G1–G7）、资源表与不变量 19/20；API 新增 `spawn` 包接口与 `VillageClassroomMixin`、资源契约 §4.5 与替换模板指南；ARCHITECTURE/COUPLING/AGENTS 更新结构、单测 45 条、Mixin 依赖与踩坑；README 增加「自然生成：平原村庄教室」并更新已知限制
- SPEC：修正阶段 1「停在 8 格」的描述（实际由 `ProjectileAttackGoal` 决定，8 格只在阶段 2~4 生效）
- API：删除已移除的 `resolveLockTarget` / `isLockMode` 条目，更新 `DEBUG` 说明
- 清理实体类里过期的注释（愤怒上限、衰减间隔、传送距离、经验值、商队）
- AGENTS 新增「分支与合并（GitHub）」：记录 `main` ruleset 的禁止删除 / 禁强推 / 必须 PR、0 必需批准、必须解决 review 线程、无 bypass 角色、合并后自动删源分支，以及 `gh pr create` → CI → `gh pr merge` 的标准流程
- 记录 ruleset 曾开启 `require_last_push_approval` 导致作者无法合并、关闭后恢复 `CLEAN` 的实测结论
- SPEC 新增 §12「生成方式（待定，未实现）」：记录结构生成／条件生成／定点触发三种候选方案，接入前需确定的问题（唯一性、持久化、SpawnGroup、和平难度、听觉初始状态），以及将来代码位置 `com.example.hush.spawn`
- README 与 AGENTS 的目录结构补充 `combat/CombatProfile.java`、`src/test` 与 `.github/workflows`
- API 修正 `combatPhaseFor` 的分档描述，并补上 `CombatProfile` 条目
- 新增 `docs/COUPLING.md`（原版依赖逐项盘点与必要性判断）、`docs/ARCHITECTURE.md`（包职责与拆分状态）、`docs/BREAKING.md`（破坏性变更与迁移）；`docs/README.md` 索引与 `AGENTS.md` 结构树同步
- CHANGELOG 改为片段生成：新增 changelog.d/ 与 ci/changelog.py，AGENTS 与文档规则同步
- 文档校验修正：API/BREAKING/COUPLING 改为补 changelog.d 片段；AGENTS 发版说明补 notes --out；weekly-tag 注释改为 notes 生成发布说明
- README 顶部与 CI 状态并列附加官方 DSH 徽章，PR 描述末尾统一附加同一徽章，并写入协作约定
- README 顶部新增 Releases、开发状态、兼容性、运行环境与许可徽章，并同步顶部徽章维护规则

## 四阶段重做（开发阶段记录）

### 破坏性变更

- 模组改名为「肃静」，Mod ID 由 `firstmob` 改为 `hush`；Java 包改为 `com.example.hush`，入口类改为 `Hush` / `HushClient`，资源命名空间改为 `assets/hush`、`data/hush`
- 注册 ID 变为 `hush:yao_yongshou`、`hush:yao_yongshou_spawn_egg`、`hush:entity.yao_yongshou.*`、`hush:yao_spit`、`hush:yao_melee`；旧存档中的 `firstmob:` 实体不再注册，需要重新召唤
- 版本号不再写成发布号，构建物统一为 `0.1.0-SNAPSHOT`（`build/libs/hush-0.1.0-SNAPSHOT.jar`）

### 新增

- 四阶段战斗：血量 ≥80% 普通、<80% Boss、<60% 完全锁定、≤30% 狂暴；阶段按当前血量动态取档
- 阶段数值：护甲 5/10/15/20；近战 5/8/8/10（阶段 3/4 分别 4/5 点穿甲）；口水 3/4/5/6（阶段 3/4 分别 3/4 点穿甲）；声波 6/8/10/14
- 距离分段：阶段 1 口水 6~24、声波 17~24；阶段 2 口水 6~16、声波 17~32；阶段 3 口水 6~16、声波 17~48；阶段 4 口水 6~16、17~24 随机档、声波 25~64
- 追击停距 8/16/16/32 格；阶段 2 超 32 格脱锁，阶段 3/4 永不脱锁；阶段 4 >64 格只追且速度再 +1
- 阶段 4 的 17~24 格随机档：75% 口水 8 点 / 25% 声波 12 点，均带击退
- 阶段 4 额外增益：跌破 30% 时获得抗性 I、生命恢复 II、速度 I、力量 I、伤害吸收 I（各 3 分钟），冷却 1 分钟，可重复触发
- 部分穿甲实现：新增 `YaoArmorPiercingDamageSource` 与 `LivingEntityArmorMixin`，在 `applyArmorToDamage` 中把穿甲值排除在护甲减伤之外，其余伤害照常结算
- 口水与近战击退分档：阶段 1 无、阶段 2 击退 I、阶段 3/4 击退 II

### 调整

- 阶段 1 保留振动听觉与愤怒：30 警觉、100 激怒；激怒后只在 17~24 格放声波，6~16 格仍吐口水；脱锁距离 24 格
- 阶段 2+ 完全不听声音，硬锁当前/最近玩家；阶段 3/4 优先上次攻击者
- Boss 形态退回沿用旧机制：连续 600 tick 无目标退回普通形态，回血 ≥80% 清除 dormant
- 速度：空闲 III；阶段 1 追逐 I；阶段 2+ 追逐 II；阶段 4 >64 格追逐 III
- Boss 血条：阶段 4 紫色并加「（狂暴）」，其余阶段红色

### 移除

- 移除 <20% 附魔金苹果效果、低血护甲 10/5、低血攻击冷却缩短 20%
- 移除 `firstmob:yao_spit_piercing` 伤害类型与 `minecraft:bypasses_armor` 追加标签（改为部分穿甲）
- 移除旧的残血锁定进入/解除条件（满血 + 30 秒无伤），改由阶段阈值接管

## 四阶段重做之前（历史记录）

> 以下是四阶段重做之前的未发布改动，其中部分数值已被现行四阶段规则取代。

### 修复

- 修复最大生命被羊驼随机化：`LlamaEntity` 生成时会把最大生命随机成 15~30，覆盖配置的 100，导致 80% / 60% / 20% 血量阈值全部失真；覆盖 `initAttributes(Random)` 为空实现后固定 100 血
- 和平难度下近战不生效：近战伤害改用自定义伤害类型 `firstmob:yao_melee`（`scaling: never`，护甲/抗性/盾牌照常结算），和平难度下仍造成 15 点伤害；同时挥击动画与 `dust_pillar` 改为按「挥击」触发，不再依赖伤害是否结算成功（创造模式等免疫目标也能看到近战动作）
- 新增近战死亡信息 `death.attack.yao_melee`：「%1$s 被 %2$s 一巴掌拍死了」
- 声波距离统一：非 Boss（激怒）与锁定模式都只有 **20~40 格**才开炮，20 格内改回口水/近战；40 格以外只追不打（此前普通模式 3~40 格都会放声波，锁定模式还没有 40 格上限）
- 修复普通模式口水被吞：`shootAt` 不再做全局限流，切目标的首发一枪必定打出；锁定模式用独立的 `nextSpitTick` 计时，不再与 `ProjectileAttackGoal` 的 34 tick 冷却叠加成约 68 tick 的空窗
- 非 Boss 远程改由愤怒档位决定：警觉（约 3 次真噪音）吐口水，激怒（约 9 次）声波替代口水；不再用固定的 9 次窗口，也不再和距离绑定
- README 的攻击距离速查按 **Boss / 非 Boss** 分列，避免两套规则混读

### 新增

- 听觉改为监守者式振动 + 每玩家愤怒：振动为主，音效只补原版不记录的声音（2 tick 配对去重）；大噪音 +12、脚步/落地/受击 +5（每类 5 秒限频）、每 20 tick -1；30 警觉吐口水、100 激怒放声波；冷静时好奇看向声源 40 tick；锁定后狂暴只改血条表现
- Boss 阶段不再接受声音，完全锁定当前/最近玩家：≤5 近战、5~16 口水 4 点、17~32 站定声波、32~40 边追边声波、40~48 只追（速度 II）、>48 放弃
- Boss 血量 <60% 时口水改为 **5 点穿甲**（新增 `firstmob:yao_spit_piercing` 并登记到 `minecraft:bypasses_armor`）
- 濒死伤害吸收由 III 下调为 II
- 粒子效果（全部为 `minecraft:` 原版粒子，服务端生成）：
  - 血量 < 80% 转 Boss 形态时释放一圈 `dust_color_transition` 尘团（熔岩橙 → 暗紫，80 颗）
  - 血量 < 20% 结算濒死效果时释放 `totem_of_undying` 粒子（100 颗，回血后再次下穿阈值会再触发）
  - 持有任意速度（I / II / III）且在地面走路时脚下拖 `firework` 粒子（每 4 tick 2 颗）
  - 近战命中时在目标脚下升起 `dust_pillar` 尘柱（6 颗，贴图取脚下方块，空气/流体退回石头）
- Boss 形态常驻增益：进入 Boss 形态始终获得**抗性提升 I**（无限时长），退回普通形态时移除
- 护甲分档：普通形态 5 点护甲 / 0 韧性；Boss 形态 20 / 0；Boss 且血量 <20% 时改为 **10 护甲 + 5 韧性**，回到 20% 以上立刻改回 20/0
- Boss 形态可退回：解除锁定后连续 **30 秒没有目标**，退回普通形态（体型 1 倍、护甲 5、力量与抗性提升消失、血条收起）；血量仍 <80% 时保持普通形态，需重新获得目标才再次变身
- 锁定模式距离重做：5~16 格口水、17~32 格站定声波、超过 32 格到 40 格边追边声波、>40 格只追不打；声波蓄力一旦开始就先打完这一发（期间不切近战/口水）
- 空闲游走：与玩家保持 **≥16 格**站距（<16 格后退、>32 格靠近、**16~32 格站定只看人**），**>48 格**传送到侧前方随机 18~22 格；落点要求 **3×3×4** 空地，玩家周围没有合适落点就退到 48~64 格外、每 5 秒重试
- 移动速度分档：游走速度 III、战斗追击速度 II、常态 Boss 形态速度 I
- 追玩家时全程挂速度 II（锁定与普通追击都一样），进入近战距离自动收回，退回 Boss 形态的永久速度 I
- 外形改为僵尸：`BipedEntityModel` + `EntityModelLayers.ZOMBIE` + 原版僵尸贴图，待机双臂前伸；近战命中播放 10 tick 的抬臂抡下动画（`ATTACK_START_AGE` 数据同步，按渲染端 age 插值）
  - 原版 `CrossbowPosing#meleeAttack` 的微幅摆动在 2 倍体型下几乎看不清，所以攻击段改成三段插值的自定义抡臂
  - 动画进度改用「命中时的 age + 渲染端 tickDelta」计算，逐帧插值，不再按整数 tick 跳变（修复卡顿与延迟）
  - 铁傀儡模型泛型绑死在 `IronGolemEntity`，无法直接复用；抡臂动作参考了它的双臂砸地
- 近战数值对齐铁傀儡：伤害 15（原 4）、`attack_knockback` 0（原 0.5），命中额外向上顶 `0.4 × (1 - 击退抗性)`
- 姚永寿改为分阶段 Boss：
  - 生成时为普通形态：100 血、护甲 0、体型 1 倍、不显示血条
  - 血量掉到 80% 以下转 Boss 形态（单向）：体型 2 倍、护甲 20、屏幕顶部红色 Boss 血条，并获得永久速度 I、力量 I
  - 血量低于 20% 时获得附魔金苹果效果：伤害吸收 II、生命恢复 II（30 秒）、抗性提升与抗火（各 5 分钟）；每次从 20% 以上掉下来触发一次
  - 血量低于 60% 进入残血锁定：死咬玩家不放，20 格内吐口水、20 格外放声波；优先咬最近打过它的玩家，被打也不换目标；目标死亡改锁最近的存活玩家
  - 锁定解除条件：自己满血且 30 秒内没有玩家造成伤害（两条同时满足）
  - 锁定近战距离放宽到 5 格（普通模式仍是 3 格）：5 格内只近战、不吐口水
  - 锁定追击加速：距离玩家 >40 格获得速度 II，回到 20 格内退回 Boss 形态的永久速度 I
  - 血量低于 20% 时攻击冷却缩短 20%：口水 34→27 tick、声波蓄力 34→27、循环 160→128
  - `BossForm` / `LowHealthTriggered` 写入 NBT，读档不会退回普通形态、濒死效果也不会立刻重刷
  - 击杀掉落 500 点经验，`setPersistent()` 常驻不被自然清除

### 文档

- 新增 `docs/SPEC.md`：行为规范（状态机、听觉判定、攻击与声波、数值总表、验收用例、已知限制）
- 新增 `docs/API.md`：接口文档（注册 ID、Java 成员与契约、Mixin 注入点、资源与数据契约、稳定度分级、扩展指南）
- 新增 `docs/README.md`：文档索引、阅读顺序与维护规则（SPEC 作为行为唯一事实来源）
- 重写 `README.md`：面向玩家的玩法速览 + 文档导航，实现细节移交 SPEC / API
- `README.md` 增加「支持的版本」表（与 `fabric.mod.json` 的 `depends` 同步：Minecraft `~1.21.1`、Fabric Loader ≥ 0.20.1、Java ≥ 21、双端安装），玩法速览按基础 / 血量阶段 / 战斗 / 攻击距离速查 / 其他重排并补齐机制
- 精简 `AGENTS.md`：删除与 SPEC 重复的行为细节，保留环境、结构、不变量、踩坑、验证与提交规范

## 初始开发版（开发阶段记录）

### 新增

- 生物「姚永寿」（`firstmob:yao_yongshou`）及其刷怪蛋
- 刷怪蛋使用自定义贴图（平面模型）

### 调整

- 实体由「完全套用村民」改为「村民外形 + 羊驼行为」
  - 只沿用羊驼的普通寻路与吐口水；商队、绑定/骑乘、繁殖、诱惑、跟随父母等目标已移除
  - 远程吐口水优先，距离太远会自动接近；3 格内近战补位
  - 开火前身体与头部转向目标
  - 同类之间不索敌、不互伤
  - 没有幼年形态：刷怪蛋不再生成小羊驼，也不能繁殖/喂食/驯服
  - 对着姚永寿使用刷怪蛋不再生出小羊驼（`createChild` 返回 null，不产生后代）
- 口水改为自定义弹体：4 点伤害 + 击退，和平难度同样生效；提高速度并降低散布
- 吐口水冷却 40 → 34 tick（缩短 0.3 秒）；锁定目标瞬间先补一枪
- 补充 `attack_damage` / `attack_knockback` 属性，修复近战崩溃
- 新增听觉索敌：20 格内玩家 5 秒发声 ≥3 次即主动吐口水攻击，非脚步声 <3 次停火，每次触发至少攻击一次
  - 脚步声只用于触发、不维持仇恨；停火后 5 秒内不会被脚步直接叫回去
  - 挖掘/放方块同样算声音；被姚永寿打出的受伤音效不计
  - 目标跑出 25 格即放弃追击
- 新增监守者声波：20 格内玩家 5 秒**非脚步**发声超过 8 次（≥9）时升级为声波模式——蓄力 34 tick 后开火，10 点穿甲伤害 + 击退，每 160 tick（8 秒）一次；目标离开 40 格或死亡才停；与吐口水互斥，但近战照常
- 修复声波误触发：走路 / 跳跃（落地）/ 受击三类各自独立，5 秒窗口内每类只记 1 次，其它声音发生即记 1 次；三类声音只记录，**不再触发攻击、也不维持仇恨**（只有真实动作声能触发）
- 近距离（3 格内）只准近战：口水与声波都被禁用，目标拉开距离后才切回远程
- 挨打反击设有上限：每次被玩家打中最多还手 3 次（口水/近战都算），打完即收手；声音触发与声波模式不受此限制
- 新增自定义音效事件（`firstmob:entity.yao_yongshou.*`，转发原版羊驼/监守者事件）：环境音、受伤、死亡、吐口水、蓄力、声波的字幕统一为「姚永寿：吼叫 / 受伤 / 死亡 / 吐口水 / 蓄力 / 音波尖啸」
- 口水击杀的死亡信息改为「XX 被 YY 的口水淹死了」（`death.attack.yao_spit`）
- 修复反击永远停不下来：清空羊驼原版 `targetSelector`（`SpitRevengeGoal` 会在清空目标后立刻重新锁定上次攻击者），反击改由 `damage()` 自己计数
- 近战改为优先级 2、3 格内接管（进出都卡距离）：被贴脸打会立刻还手，目标退出后立刻交还远程

### 工程

- 清理 Fabric 模板示例 mixin 与临时日志
- 完善 README 与 `fabric.mod.json` 元数据
