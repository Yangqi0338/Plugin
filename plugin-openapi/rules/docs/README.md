<!-- generated: project-skill-docs-v1 -->
# plugin-openapi 参考资料索引

本目录是 plugin-openapi 的按需参考库，不是独立规则入口。施工时先读取同级 SKILL.md 与 rules/ 三份规则，再按任务类型和业务关键词加载最少必要文档；不得把整目录当作代码事实。

## 加载顺序

1. 需求拆解：读取 capability-template.md，并定位与业务关键词对应的资料。
2. 关系分析：读取 codegraph-query-guide.md，完成 status/sync、入口、调用方、下游和 impact 查询。
3. 施工落地：登记端点、能力卡片、跨单元契约和验收命令，再修改代码。
4. pre Code Review：读取 review-checklist.md，只检查本次变更涉及的能力。
5. 排障回归：读取 troubleshooting.md 与 FindBugs.md，保留证据和回归结果。

## 文档路由

| 文档 | 使用时机 | 输出要求 |
|---|---|---|
| capability-template.md | 新增或补充业务能力 | 能力卡片、状态、红线、验收 |
| codegraph-query-guide.md | 查入口、调用方、下游、影响范围 | 查询命令、结果、未解析关系 |
| review-checklist.md | pre Code Review 或提交前检查 | 通过项、问题项、证据缺口 |
| troubleshooting.md | 报错、数据异常、链路中断、回归排查 | 症状、根因、修复、回归 |
| endpoint-catalog.md | 维护 Controller、消息、任务、RPC/Facade | 已证实的入口和下游链路 |

业务资料以本目录中新增的领域文档为准；没有证据的能力不填入 SKILL.md，不用类名或 Mermaid 猜测。

## SPU 标签展示

已实现能力、已核实入口和验证边界见 [SPU 标签能力卡片](spu-display-tags.md)
