# 变更片段

开发期的每条改动写成一个片段文件；`CHANGELOG.md` 由发版脚本生成，**不要手改、不要为了写而读它**。

## 命名

`YYYY-MM-DD-HHMM-<kind>.md`，`kind` 只有五种（`new` 自动生成；同一分钟重名时追加 `-2`）：

| kind | 汇总到 |
| --- | --- |
| `added` | 新增 |
| `fixed` | 修复 |
| `changed` | 调整 |
| `engineering` | 工程 |
| `docs` | 文档 |

## 写法

一个文件一条或多条，正文只写 `- ` 开头的列表项，不写标题：

```markdown
- 挑衅者资格在离线/旁观期间保留，返回后继续索敌
```

## 命令

```powershell
python ci\changelog.py new docs "重排 AGENTS.md，细节迁至 PITFALLS 与 DEV-ENV"
python ci\changelog.py notes                    # 预览当前片段
python ci\changelog.py notes --out build\release-notes.md
```

发版流程见 [DEV-ENV §10](../docs/DEV-ENV.md#10-发版与发布说明)。
