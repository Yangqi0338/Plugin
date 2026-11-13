# 入口目录

维护本单元已经 CodeGraph 确认的 HTTP Controller、消息消费者、定时任务和 RPC/Facade 入口。

| 类型 | 类/处理器 | Endpoint/Topic/Job | 输入 | 身份/权限 | 下游 | CodeGraph 查询日期 |
|---|---|---|---|---|---|---|
| 待补 | 先查询 | 待补 | 待补 | 待补 | 待补 | 待补 |
| HTTP | EvidenceController#groupEvidence | POST /blockchain/evidence/groupEvidence | bizGroupNo (@RequestParam; 归属固定供应商 PurseEnum.User.SUPPLIER) | 未鉴权 (与同控制器既有端点口径一致, C 端上线前需登录态圈定) | EvidenceDomain#listByGroupNo → EvidenceRepository#listAllByGroupNo → block_evidence (全状态, 不走缓存) | 源码直读 (codegraph 未装), 2026-11-13 |

禁止使用猜测路径；新增入口后同步 SKILL.md 的端点表。
