# 验证（VERIFY）

本文件是 [AGENTS](../../AGENTS.md) 的验收细则：从构建到实机复核的顺序、每步判定与自动化覆盖不到的项目。命令与环境细节见 [DEV-ENV](../DEV-ENV.md)，验收用例本身在 [SPEC §10](../SPEC.md#10-验收用例)，测试分层见 [ARCHITECTURE §6](../ARCHITECTURE.md#6-测试覆盖与边界)。

## 1. 顺序

```powershell
cd D:\pcl\FirstMob
# 先按 [AGENTS §3](../../AGENTS.md#3-常用命令) 设 JAVA_HOME / GRADLE_USER_HOME

.\gradlew.bat build          # 1. 编译 + 单测
.\gradlew.bat runClient      # 2. 开发客户端进世界
```

1. `build`：`BUILD SUCCESSFUL`，单测 **54** 条全绿。本地 `build` **不校验** JSON 与语言键，这两项由 CI 独立步骤执行（CI 同样跑 `build`）。
2. `runClient`：进世界不抛 `InvalidMixinException`；测试前先 `/kill @e[type=hush:yao_yongshou]` 再 `/summon hush:yao_yongshou ~ ~ ~`。
3. 手工回归：按 [SPEC §10](../SPEC.md#10-验收用例) 逐项做，改到哪条验哪条；改教室加 [§10.1](../SPEC.md#101-村庄教室验收)（G1～G7）。
4. 服务端冒烟：按 [DEV-ENV §5](../DEV-ENV.md#5-本地复现服务端冒烟) 跑 23 项断言（CI 门槛 23 项全过）。
5. 把「没验证什么」写进 PR 正文（[GIT-PR §3](GIT-PR.md#3-pr-正文)）。

结果可疑时先 `.\gradlew.bat clean build` 复现，再判断是代码还是环境。

## 2. 手工回归要点

- 阶段与数值：按 A1～A16 验档位切换、回血降档与声波/口水/近战的实际点数；穿甲值要对着生存玩家护甲看（A9、A10、A28）。
- 索敌与资格：A18、A24、A33～A36、A38、A39；离线/旁观保留资格、死亡即清，日志关键字 `HEARING forget`。
- 教室：G1～G7；自然生成比例与「每村最多一间」按 [SPEC §12.2](../SPEC.md#122-生成规则代码) 判定。
- 表现：A29、A30、A31；血条颜色、字幕与音效、注视遮挡。

## 3. 服务端冒烟

命令、`server.properties` 与 datapack 放置见 [DEV-ENV §5](../DEV-ENV.md#5-本地复现服务端冒烟)；假玩家脚本 `ci/fake_player_smoke.py` 产出 `build/smoke-report.txt`，23 项断言全过才与 CI 等价。

## 4. 失败排查

`BUILD FAILED`、`InvalidMixinException`、冒烟 PASS 不足、`gh` 未登录等常见现象的对照表在 [DEV-ENV §9](../DEV-ENV.md#9-常见失败与排查)；只贴任务名 + 关键报错行 + `git status --short`，不贴整份日志。

## 5. 自动化覆盖不到的项目

下列项目必须在 PR 正文写明未验证，不能以构建、单测或冒烟通过代替：

- 具体伤害与穿甲数值（无甲/有甲、阶段 3/4 的 3/4/5 点穿甲）；
- 真实近战 11 点（阶段 3 力量 I 下的最终属性攻击力）；
- Boss 血条、音效与粒子表现；
- 原版贴图与音效事件是否被改名（`textures/entity/zombie/zombie.png`、`EntityModelLayers.ZOMBIE`、`minecraft:entity.llama.*` / `warden.*`），CI 的 JSON/语言键校验查不出；
- 离线重连与真实断线（Carpet 假玩家只能模拟 `/kill` 后断开，不触发 `onDeath`）；
- 阶段 4 额外增益的实际触发与再生层所有权（`hiddenEffect` 时序）。

## 6. 记录

验收用例编号（A*、G*）在 PR 与片段中直接引用，不新造编号。片段写法见 [changelog.d/README](../../changelog.d/README.md)。
