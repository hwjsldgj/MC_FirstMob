# 开发环境与工具链

本文件是 [AGENTS.md](../AGENTS.md) 常用命令部分的细节展开：路径、镜像、两套游戏目录、冒烟复现、`gh` 与 CI 配置。日常只需记住 AGENTS 里的三条命令；换机器、排查下载/登录/CI 问题时看这里。

## 1. 宿主与路径

| 项目 | 值 |
| --- | --- |
| 工作区根 / cwd | `D:\pcl` / `D:\pcl\FirstMob`；相对路径按 cwd 解析，操作 PCL 根目录的其他文件时写绝对路径 |
| JDK | `D:\pcl\jdk-21`（Microsoft OpenJDK 21.0.13.0.2 LTS），用 `JAVA_HOME` 指向它 |
| Gradle 缓存 | `D:\pcl\gradle_cache`（`GRADLE_USER_HOME`） |
| Gradle | 9.4.0（wrapper 指定；Loom 1.15.5 的 `-remap` 插件要求 9.x） |
| 项目仓库 | `D:\pcl\FirstMob`（git）；`D:\pcl` 本身不是仓库，不要 `git init` |

- 仓库不写 `org.gradle.java.home`：本机路径写进仓库会让他人机器与 CI 直接构建失败，本地与 CI 都靠 `JAVA_HOME` 选 JDK 21。
- `run/`、`build/`、`.gradle/`、`*.log` 在 `.gitignore` 中；`run-client-test.log` 属本地日志，不要提交。
- PCL 根目录的其余内容（`jdk-21/`、`gradle_cache/`、`.minecraft/`、`PCL/` 配置与日志、启动器 exe、`整合包/`、`schematic-manager/`）与本项目无关或只读，未经明确要求不要修改。

## 2. 两套游戏目录（不要混用）

| 用途 | 路径 | 说明 |
| --- | --- | --- |
| 开发客户端 | `FirstMob/run/` | `gradlew.bat runClient` 的独立游戏目录；存档 `run/saves/新的世界`，日志 `run/logs/latest.log` |
| PCL 实例 | `D:\pcl\.minecraft\versions\1.21.1-Fabric 0.20.1_mod\` | 手工验证正式 jar 用；版本隔离，`mods/` 目前只有 `fabric-api-0.116.17+1.21.1.jar` |

手工验证 jar：把 `build/libs/hush-1.0.0-beta.1.jar` 复制进**该实例**的 `mods/`，再用 PCL 启动这个实例。两套目录互不影响，不要把一边的存档或配置当成另一边。

## 3. 网络与镜像

- Maven 走阿里云镜像，Gradle 发行包走腾讯云，Loom 的库与版本清单走 BMCLAPI（`loom_libraries_base` / `loom_version_manifests`）。
- `loom_resources_base` 单独走官方 `resources.download.minecraft.net`：BMCLAPI 的 assets 会卡在大体积语言文件（600~770 KB）上，`runClient` 停在 `:downloadAssets`；2026-11-21 实测官方 CDN 可直连并下完。CI runner 在海外，`LOOM_ARGS` 已整体改回官方源。
- 下载失败先看 `gradle_cache` 是否已有缓存；不要擅自换全局代理或改镜像地址。

## 4. 常用命令

```powershell
cd D:\pcl\FirstMob
$env:JAVA_HOME='D:\pcl\jdk-21'
$env:GRADLE_USER_HOME='D:\pcl\gradle_cache'

.\gradlew.bat build      # 编译 + 单测；不校验 JSON/语言键（由 CI 独立步骤执行）；产物 build/libs/hush-1.0.0-beta.1.jar
.\gradlew.bat test       # 只跑纯逻辑单测：54 条 / 8 个类，不需要进入游戏
.\gradlew.bat runClient  # 开发客户端，日志 run/logs/latest.log
git status --short
git log --oneline -5
```

单测分布（总数 54）：`CombatProfile` 10、`AngerLedger` 16、`AttackBand` 6、`ClassroomPolicy` 6、`GazeWatch` 5、`SonicCycle` 5、`ArmorPiercing` 5、`TeleportSearch` 1。

## 5. 本地复现服务端冒烟

```powershell
cd D:\pcl\FirstMob
# 1) 准备：python ci\fetch_carpet.py（固定版本 Carpet 1.4.147 放进 run/mods）
# 2) run/eula.txt 写 eula=true；run/server.properties 设
#    level-name=smoke、enable-rcon=true、rcon.port=25575、rcon.password=hush-smoke、
#    level-type=minecraft\:flat（冒烟世界必须超平坦，否则注视用例无法触发）
# 3) run/smoke/datapacks 下放好 ci/smoke-datapack，否则不会打印 HUSH_SMOKE_* 标记
$env:HUSH_DEBUG='1'      # 调试开关：runServer 也可用 -Phush.debug=true，只认 1/true；其他 JVM 运行方式加 -Dhush.debug=true
.\gradlew.bat runServer
# 4) 看到 HUSH_SMOKE_DONE 后，在 ci 目录跑（脚本自己停服）：
cd ci
python fake_player_smoke.py --report ..\build\smoke-report.txt --log ..\run\logs\latest.log
# 只想手动发指令时：
python rcon_cmd.py 127.0.0.1 25575 hush-smoke --file <命令文件>
```

假玩家脚本共 24 项断言，CI 门槛为 `grep -c '^- PASS'` = 24（全部通过）；其中阶段 4 回归会先确认脱战无限再生 I 已生效，再检查突破 30% 后可见层为限时再生 II 且 NBT 无 `hidden_effect`。

## 6. GitHub CLI 环境

- `gh` 在 PATH 中时直接调用；不在 PATH 时用完整路径 `C:\Program Files\GitHub CLI\gh.exe`（备用）。
- 宿主进程环境缺 `APPDATA` / `LOCALAPPDATA` 时会误报未登录，先设：

  ```powershell
  $env:APPDATA='C:\Users\90579\AppData\Roaming'
  $env:LOCALAPPDATA='C:\Users\90579\AppData\Local'
  ```

- 仓库 `hwjsldgj/MC_FirstMob`（public）。规则集用 `gh api repos/hwjsldgj/MC_FirstMob/rulesets` 查，关键现状（2026-12-21 00:30 核实）：禁止删除 `main` 与强推；必须走 PR；0 个必需批准但必须解决全部 review 线程；无 bypass 角色（`--admin` 也绕不过）；必需检查 `build`；自动合并关闭。合并后自动删源分支由仓库设置负责，不在 ruleset 规则内。

> **历史实测**：2026-11-19 规则集曾开启 `require_last_push_approval`，作者 `gh pr merge` 被拒（`the base branch policy prohibits the merge`）；关闭该选项后恢复 `CLEAN`。若重新开启，需要第二个账号批准或先改规则集。

## 7. CI 工作流

`.github/workflows/build.yml`，PR 与 `main` push 触发，JDK 21，两个 job：

- `build`（必需检查）：JSON/语言键校验 → `./gradlew build`（含单测）→ 上传 `hush-*.jar`（排除 `-sources.jar`）；失败时上传测试报告。
- `smoke`：无头 `runServer` 两阶段 —— ① 用 `ci/smoke-datapack` 验证启动、Mixin、实体注册、summon；② 假玩家脚本（Carpet 1.4.147，SHA-512 校验）跑 24 项断言，门槛 24 项全部通过，最后 RCON 停服。纯文档 PR 自动跳过。
- action 按 commit SHA 固定，`runs-on: ubuntu-24.04`，由 dependabot 每周升级。

## 8. 权限与隐私

- 权限取决于会话开始时的快照（Full Access 下命令直接执行）；若被拒，按提示对**同一条命令**提升权限重试一次并在理由里说明，不要改 ACL 绕过。
- 只读检查优先，不要长期用全权限跑无关命令。
- 不要把 `.minecraft/launcher_profiles.json`、`PCL/config.v1.yml`、账号令牌或完整启动器日志贴进对话、提交或文档。

## 9. 常见失败与排查

先定位到具体的 Gradle 任务名或异常类，再对照下表；不要盲目 `clean` 或重装 JDK。

| 现象 | 常见原因 | 处理 |
| --- | --- | --- |
| `BUILD FAILED` + `Could not resolve` / 长时间停在 `:downloadAssets` | 镜像或缓存未命中 | 先看 `D:\pcl\gradle_cache` 是否已有对应依赖；镜像配置见 §3，日志仍在输出 `Downloading` 就再等 |
| `Unsupported class file major version` / `无效的发行版本` | `JAVA_HOME` 没指向 JDK 21 | 每个会话都要设 `$env:JAVA_HOME='D:\pcl\jdk-21'`；仓库故意不写 `org.gradle.java.home` |
| `Timeout waiting to lock ...` | 同时跑了两个 Gradle（例如 `runClient` 未关） | 关掉另一个进程；必要时 `gradlew.bat --stop` |
| 单测失败但刚在本地跑绿 | 增量产物或旧 class | `clean build` 先复现，再判断是代码还是环境 |
| `InvalidMixinException` | 注入点签名与 1.21.1 不符，或 `required: true` 的 Mixin 没注入 | 只支持 1.21.1；对照 [API](API.md) 的 Mixin 清单与描述符 |
| 进游戏粉黑格 / 无声 | 原版贴图或音效事件被改名 | CI 查不出，手工核 `textures/entity/zombie/zombie.png` 与 `entity.llama.*` 事件名 |
| 冒烟 PASS < 24 | 未超平坦、缺 datapack、Carpet 未加载 | 先核 §5 的 `level-type=minecraft\:flat`、`run/smoke/datapacks`、`run/mods`；报告在 `build/smoke-report.txt` |
| `gh` 报未登录 / 找不到命令 | `APPDATA`、`LOCALAPPDATA` 缺失或不在 PATH | 见 §6：在 PATH 中直接调用，否则用完整路径 |
| `gh pr merge` 被 ruleset 拒 | 分支保护要求第二人批准 | 见 §6 的实测记录，不要关规则集凑合 |

排查完仍不明确的，把失败的任务名 + 关键报错行 + `git status --short` 一起贴出来，不要贴整份日志。

## 10. 发版与发布说明

开发期只写 `changelog.d/` 片段，`CHANGELOG.md` 由脚本生成，平时不读也不手改。

```powershell
cd D:\pcl\FirstMob
python ci\changelog.py new docs "改了什么"        # 一条改动一个片段
python ci\changelog.py notes                       # 预览（可 --out build\release-notes.md）
python ci\changelog.py release --version <version> --write   # 冻结进 CHANGELOG，并清空片段
```

发布同一份说明到 tag 与 Release（把 `<version>` 换成新版本号；当前 `gradle.properties` 为 `1.0.0-beta.1`，已发布，勿用占位值重复创建旧 tag）：

```powershell
git tag -a v<version> -F build\release-notes.md
git push origin v<version>
gh release create v<version> --title "<version>" --notes-file build\release-notes.md
```

- 片段命名 `YYYY-MM-DD-HHMM-<kind>.md`（`new` 自动生成，同分钟重名加 `-2`），`kind` 取 `added` / `fixed` / `changed` / `engineering` / `docs`；正文只写 `- ` 条目，续行缩进两格，见 [changelog.d/README.md](../changelog.d/README.md)。
- `release --version` 必须是 `1.0.0-beta.1` 这种形式（不带 `v`），且不能与 `CHANGELOG.md` 已有小节重名；`--date` 为 `YYYY-MM-DD`。写错直接报错退出，不会落盘。
- `release` 不加 `--write` 只预览；写入成功后才会删除片段，失败时片段保留。`notes` 在没有片段时打印提示并以 exit 0 结束。
- 破坏性变更仍需先登记 [BREAKING](BREAKING.md)，Release 不能替代仓库内记录。
- **发布说明质量**：当前 `1.0.0-beta.1` 的发布正文是历史累积的原始片段，含中间阶段的数据与旧口径，不能当作当前行为依据；请以根目录当前 [README](../README.md)、[SPEC](SPEC.md)、[API](API.md) 为准。**未来发版**必须从 `changelog.d/` 片段整理出面向用户的说明（新增、变化、修复与已知限制），不要再用累积旧条目原样堆叠；`CHANGELOG.md` 仍由脚本生成，不手改。

### 周更 tag

`.github/workflows/weekly-tag.yml`，每周一 **08:00（Asia/Shanghai，cron `0 0 * * 1` UTC）**给 `main` 打注释 tag `v<version>-<yyyymmdd>`（`version` 取 `gradle.properties`，去掉 `-SNAPSHOT`）。

| 条件 | 行为 |
| --- | --- |
| 该 commit 的 `build` 未完成或未通过 | 跳过，日志输出 `::notice` |
| 自上一个 `v*` tag 起无提交 | 跳过 |
| 改动全部是 `*.md` / `docs/` / `changelog.d/` | 跳过 |
| HEAD 已有 tag，或当日 tag 已存在 | 跳过 |
| 以上均满足，构建成功 | 打带注释的 tag 并推送；同名 Release 附上 `./gradlew clean build` 产出的 jar |
| 以上均满足，构建失败 | tag 照常推送；Release 正文注明构建失败、**不上传任何附件**（若重跑，旧附件一并删除），job 标红 |

手动预演：`gh workflow run weekly-tag.yml -f dry_run=true`；发布已有 tag：`gh workflow run weekly-tag.yml -f tag=v1.0.0-beta.1`；查历史：`gh run list --workflow weekly-tag.yml`。tag 说明取自上一个 tag 至 HEAD 的 commit 标题（仓库还没有 tag 时从首个提交起算）；Release 正文同样是这个范围，附件名取 `gradle.properties` 的 `version`（当前为 `hush-1.0.0-beta.1.jar`）。
