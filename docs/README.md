# 文档索引

本项目只保留常用项目文档，不写重复的流程说明。

| 文档 | 内容 | 读者 |
| --- | --- | --- |
| [README](../README.md) | 玩法、安装、数值速览、已知限制 | 玩家 |
| [AGENTS](../AGENTS.md) | AI/协作者入口、命令、关键约束 | AI / 协作者 |
| [SPEC](SPEC.md) | 行为、数值、状态机、验收（唯一事实来源） | 策划 / 测试 / 开发 |
| [ARCHITECTURE](ARCHITECTURE.md) | 包职责、状态归属、数据流、测试边界 | 开发者 |
| [API](API.md) | 注册 ID、Java 接口、Mixin、资源契约、排障 | 二次开发 / 维护者 |
| [DEV-ENV](DEV-ENV.md) | 环境、命令、冒烟、CI、排障、变更片段 | 协作者 |
| [PITFALLS](PITFALLS.md) | 关键约束与踩坑（P1-01～P8-10） | 开发者 |

## 阅读建议

- 玩家：`README.md`。
- 改行为/数值：`SPEC.md` → 代码 → `ARCHITECTURE.md` / `PITFALLS.md`。
- 接 API/改资源：`API.md`。
- 本地运行/提交：`AGENTS.md` → `DEV-ENV.md`。

## 维护规则

- 行为与数值以 `SPEC.md` 为准；接口与 ID 以 `API.md` 和代码为准。
- 改行为先改 SPEC，再改代码，并补 `changelog.d/` 片段。
- 文档只写代码或工作流不能自动保证的内容；能由构建、测试、CI 强制检查的，不在这里重复。
- 文档之间使用相对链接；改标题时同步锚点。
- 正文用中文；ID、类名、方法名、JSON 字段保持英文。
