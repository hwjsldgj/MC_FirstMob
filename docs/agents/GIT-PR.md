# Git 与 PR（GIT-PR）

本文件是 [AGENTS](../../AGENTS.md) 的 Git/PR 细则：分支、提交信息、PR 正文与徽章、评审与合并、发版触发。仓库规则集的当前状态与 `gh` 环境细节见 [DEV-ENV §6](../DEV-ENV.md#6-github-cli-环境)，操作流程见 [WORKFLOW](WORKFLOW.md) 与 [VERIFY](VERIFY.md)。

## 1. 分支

- 大改动一律开新分支，不从 `main` 直接提交；分支描述用**英文**，只允许两种前缀：
  - `feat/<简短描述>`：功能分支；
  - `fix/<简短描述>`：修复分支。
- 分支名保持短、全小写、连字符分隔；一个分支只做一个任务。
- 合并后源分支由仓库设置自动删除，不需要手工清理。

## 2. 提交信息

格式 `类型：描述`，描述用中文（全角冒号）：

| 类型 | 用途 |
| --- | --- |
| `功能：` | 新增内容或行为 |
| `修复：` | 修复问题 |
| `重构：` | 不改变行为的代码调整 |
| `文档：` | 文档变更 |
| `杂项：` | 构建、配置、杂务 |
| `合并：` | 合并分支 |
| `流水线：` | CI 配置 |
| `测试：` | 测试相关 |
| `格式：` | 纯格式调整 |

- 提交粒度：一次提交只包含一个独立完整任务；不提交只改注释或夹带无关文件的改动。
- 行为变更、接口变更与文档同步放在同一任务内，但 `SPEC`/`API` 更新与实现可以分成能独立构建的提交。

## 3. PR 正文

必填三项，顺序固定（模板 [.github/pull_request_template.md](../../.github/pull_request_template.md) 已预置）：

1. **改了什么**：改了哪些文件、规则或接口。
2. **怎么验证的**：实际跑过的命令、断言数、手工回归编号（如 `A9`、`G4`）。
3. **没验证什么**：自动化覆盖不到的项目照实列出，见 [VERIFY §5](VERIFY.md#5-自动化覆盖不到的项目)。

每个新增 PR 的描述末尾必须附官方 DSH 徽章；编辑 PR 描述时也保持在正文末尾。统一使用下面的链接徽章，不重绘、不改色、不替换链接：

```markdown
[![](https://img.shields.io/badge/powered_by-dsh-4D6BFE?style=flat-square&logo=deepseek&logoColor=white)](https://github.com/deepseek-ai/deepseek-harness)
```

- 用 `gh pr create --body` / `--body-file` 时，正文末尾同样要带该徽章；只用模板创建的 PR 已含徽章，改正文后要重新确认仍在末尾。
- 只写结论与证据，不贴整份日志；排查失败时给任务名、关键报错行与 `git status --short`（见 [DEV-ENV §9](../DEV-ENV.md#9-常见失败与排查)）。

## 4. 标准流程

```powershell
cd D:\pcl\FirstMob
git switch -c feat/short-description
git add <只列本次文件>
git commit -m "功能：描述本次变更"
git push -u origin feat/short-description
gh pr create --base main
```

1. 开 PR 后等必需的 `build` 检查变绿，并解决全部 review 线程（规则集见 §5，CI 内容见 [DEV-ENV §7](../DEV-ENV.md#7-ci-工作流)）。
2. `gh` 不在 PATH 或报未登录时，按 [DEV-ENV §6](../DEV-ENV.md#6-github-cli-环境) 处理。

## 5. 仓库规则集（`main`）

现状（仓库 `hwjsldgj/MC_FirstMob`，2026-12-21 00:30 核实，查询命令与变更记录见 [DEV-ENV §6](../DEV-ENV.md#6-github-cli-环境)）：

- 禁止删除 `main`、禁止强推；必须走 PR；必需检查 `build`；
- 必须解决全部 review 线程；没有必需批准数；无 bypass 角色（`--admin` 也绕不过）；自动合并关闭；
- 合并后自动删源分支由仓库设置负责，不在 ruleset 规则内。

历史实测：2026-11-19 曾开启 `require_last_push_approval`，作者 `gh pr merge` 被拒（`the base branch policy prohibits the merge`），关闭后恢复 `CLEAN`；若重新开启，需要第二个账号批准或先改规则集。

## 6. 发版与周更

开发期只写 `changelog.d/` 片段；`CHANGELOG.md` 由 `python ci\changelog.py release --version X --write` 生成，平时不读、不手改。完整命令、片段命名与「发布说明质量」要求见 [DEV-ENV §10](../DEV-ENV.md#10-发版与发布说明)。

周更自动发布（[weekly-tag.yml](../../.github/workflows/weekly-tag.yml)）：每周一把 `main` 的当前版本打 tag 并附 jar 到同名 Release；跳过条件、构建失败处理、`dry_run` / `tag` 参数与手动命令只在 [DEV-ENV §10 周更 tag](../DEV-ENV.md#周更-tag) 维护，此处不重复。
