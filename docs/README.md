# 文档导航

按当前问题查阅对应资料，无需在会话开始时通读。架构和功能描述可能落后于实现，使用时对照代码、测试与决策来源；历史建议不代表已经实施。

| 想了解什么 | 去哪里查 |
| --- | --- |
| 项目介绍、后端与 Web 开发命令、架构说明 | [项目 README](../README.md#三快速上手)、[架构概览](../README.md#四架构概览)、[开发检查](../README.md#八进一步参与) |
| 旅行助手开发进度、下一步与验收场景 | [旅行助手开发路线图](旅行助手开发路线图.md) |
| Kotlin 桌面端运行、测试、打包与代码边界 | [客户端说明](../client/README.md) |
| Ubuntu 发布、回滚、Windows 联调 | [部署说明](../deploy/README.md) |
| 当初为什么这样设计、什么条件下需要重审 | [决策索引](decisions/README.md) |
| 行程接口的设计与返回样例 | [接口草案](行程接口草案.md)、[JSON 样例](itinerary-response.example.json)；实际契约核对后端 `app/models/itinerary.py` 与 `tests/test_itinerary_contract.py` |
| 早期背景、审查和重构建议 | [旧版项目资料](参考.md)、[初始审查](review1.md)、[重构建议](重构建议.md)；仅作历史参考，结论需重新核实 |

## 查实现时的入口

以下路径相对仓库根目录，按涉及的模块打开：

- 后端：`backend/app/api/routes/` 接口，`services/` 编排，`workflow/` 与 `agent/` 模型执行，`config.py` 配置定义。
- 工具与知识检索：`backend/app/tools/`、`backend/app/rag/`。MCP 连接仍有桩实现，接入前检查 `tools/mcp/adapter.py` 与 `app/main.py`。
- 应用用户记忆：`backend/app/memory/`；它管理旅行用户的对话和画像。画像向量生成与相似用户检索仍为占位，核对 `long_term.py`。项目开发决策另存于本目录的 `decisions/`。
- Web：`frontend/src/`。桌面端：`client/shared/` 共享逻辑与 `client/desktopApp/` 启动入口。

## 维护位置

开发和部署操作更新对应说明，重要取舍按决策索引中的格式独立记录。根目录 `AGENTS.md` 与 `CLAUDE.md` 只保留必要规则和查询入口，不追加架构长文或会话历史。原 `CLAUDE.md` 中重复的架构、命令不再保留第二份；旧文本可从 Git 历史查看。
