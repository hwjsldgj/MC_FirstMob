# 开发环境

## 1. 本机路径与环境

当前 Windows 开发机约定：

```powershell
$env:JAVA_HOME='D:\pcl\jdk-21'
$env:GRADLE_USER_HOME='D:\pcl\gradle_cache'
```

- Minecraft 版本：1.21.1；Fabric Loader：0.20.1；Fabric API：0.116.17+1.21.1；Loom：1.15.5。
- 仓库：`D:\pcl\FirstMob`。
- 本地 `gradle.properties` 的 Loom 镜像指向 BMCLAPI；CI 使用官方源参数覆盖。
- 不要提交 `.minecraft`、启动器配置、日志或账号信息。

## 2. 开发目录

开发客户端使用仓库的 `run/` 目录；手工测试 jar 时再复制到实际游戏实例：

```powershell
.\gradlew.bat runClient
```

手工验证 jar：把 `build/libs/hush-1.0.0-beta.1.jar` 放进对应实例的 `mods/`，再用启动器启动那个实例。两套目录互不影响，不要把存档、配置或日志混在一起。

## 3. 构建与运行

```powershell
cd D:\pcl\FirstMob
$env:JAVA_HOME='D:\pcl\jdk-21'
$env:GRADLE_USER_HOME='D:\pcl\gradle_cache'

.\gradlew.bat test        # 纯逻辑单测 82 条 / 12 个类，不启动游戏
.\gradlew.bat build       # 编译 + 单测；产物 build/libs/hush-1.0.0-beta.1.jar
.\gradlew.bat runClient   # 开发客户端
.\gradlew.bat runServer   # 无头服务端（冒烟用）
```

本地 `build` 不校验资源 JSON/语言键；CI 会单独校验这两项。

## 4. 测试与冒烟

单测分布（82 条）：

| 测试类 | 数量 |
| --- | --- |
| `CombatProfileTest` | 10 |
| `AngerLedgerTest` | 16 |
| `AttackBandTest` | 6 |
| `ClassroomPolicyTest` | 6 |
| `GazeWatchTest` | 5 |
| `SonicCycleTest` | 5 |
| `ArmorPiercingTest` | 5 |
| `TeleportSearchTest` | 1 |
| `SonicBarrageTest` | 12 |
| `DashStateTest` | 9 |
| `ClearAreaTest` | 4 |
| `ClearCooldownTest` | 3 |

单测覆盖纯数值/几何/状态机；Mixin 实际注入、实体 tick、世界交互、客户端渲染和网络同步仍需进游戏或服务端冒烟验证。

### 服务端冒烟

冒烟脚本在 `ci/`：

```powershell
python ci\fetch_carpet.py       # 下载固定版本 Carpet 到 run/mods
# 准备 run/eula.txt=true；server.properties 使用超平坦、enable-rcon=true、rcon 端口 25575、密码 hush-smoke
# 把 ci\smoke-datapack 放到 run\smoke\datapacks\hush-smoke
$env:HUSH_DEBUG='1'
.\gradlew.bat runServer
# 看到 HUSH_SMOKE_DONE 后，在 ci 目录运行：
python fake_player_smoke.py --report ..\build\smoke-report.txt --log ..\run\logs\latest.log
```

脚本共 23 项断言，门槛为 23 项全部 PASS。冒烟不覆盖无伤声波升级/处决、清场、冲刺和真实战斗数值。

## 5. CI 工作流

`.github/workflows/build.yml` 在 PR 和 `main` push 时运行：

- `build`：JSON 语法与中英语言键校验 → `./gradlew build` → 上传主 jar（排除 sources jar）。
- `smoke`：无头 `runServer`，启动、实体注册、数据包命令与假玩家 23 项断言；纯文档改动可跳过。
- 规则集要求 PR、必需 `build` 检查、解决讨论线程；不要在文档里重复这些可由仓库规则/工作流强制执行的流程。

## 6. 变更片段与发布

开发期改动写 `changelog.d/` 片段；`CHANGELOG.md` 由发版脚本生成，不手改。

命名：`YYYY-MM-DD-HHMM-<kind>.md`；kind 只有：

| kind | 归入 |
| --- | --- |
| `added` | 新增 |
| `fixed` | 修复 |
| `changed` | 调整 |
| `engineering` | 工程 |
| `docs` | 文档 |

正文只写 `- ` 列表项，不写标题。

```powershell
python ci\changelog.py new docs "说明"
python ci\changelog.py notes
```

发版时由 `ci/changelog.py release` 生成/更新 `CHANGELOG.md`；`weekly-tag.yml` 负责周更 tag 与 Release。版本号改 `gradle.properties` 的 `version`，并同步 `README`/`SPEC` 中出现的当前版本号。

## 7. GitHub CLI

仓库为 `hwjsldgj/MC_FirstMob`。若 `gh` 误报未登录，先补：

```powershell
$env:APPDATA='C:\Users\90579\AppData\Roaming'
$env:LOCALAPPDATA='C:\Users\90579\AppData\Local'
```

`gh` 不在 PATH 时使用 `C:\Program Files\GitHub CLI\gh.exe`。

## 8. 常见失败排查

| 现象 | 优先检查 |
| --- | --- |
| `JAVA_HOME is not set` / 编译版本不对 | JDK 21 路径、`JAVA_HOME` |
| Gradle 锁/依赖下载慢 | `GRADLE_USER_HOME`、镜像、是否残留 daemon |
| `InvalidMixinException` | 目标方法签名、`hush.mixins.json`、Loom 重映射 |
| 资源 JSON 报错 | `python -m json.tool` 或 CI 的 `jq` 校验 |
| 语言键不一致 | `zh_cn.json` / `en_us.json` 键集合 |
| 冒烟 PASS 不足 23 | 看 `build/smoke-report.txt` 与 `run/logs/latest.log` 对应 FAIL 行 |
| 客户端粉黑格/无声 | 模型 parent、贴图路径、`sounds.json` 的 `type: event` |
| 穿甲无效 | `LivingEntityArmorMixin` 是否加载、伤害源是否为 `YaoArmorPiercingDamageSource` |
| `gh` 未登录/规则拒绝 | 补 `APPDATA`/`LOCALAPPDATA`，或检查规则集与 PR 状态 |
