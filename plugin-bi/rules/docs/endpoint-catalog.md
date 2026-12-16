# 入口目录

维护本单元已经 CodeGraph 确认的 HTTP Controller、消息消费者、定时任务和 RPC/Facade 入口。

| 类型 | 类/处理器 | Endpoint/Topic/Job | 输入 | 身份/权限 | 下游 | CodeGraph 查询日期 |
|---|---|---|---|---|---|---|
| HTTP | AdminController#aiOverview | POST /bi/admin/ai/overview | 无 | 登录态(与平台首页三接口一致) | AdminService#aiOverview → AdminStatDomain#aiOverview → BiStatSumDomain(实时表+日表) + AiModelConfigApi#runningGenerationModelCount | 2026-10-20(源码核实) |
| HTTP | AdminController#todayCallCount | POST /bi/admin/ai/today-call-count | 无 | 登录态(与平台首页三接口一致) | AdminService#todayCallCount → AdminStatDomain#todayCallCount → BiStatSumDomain(TODAY, 仅实时表) | 2026-10-21(源码核实) |
| HTTP | MmtHomeController#mmtHomeTodo | POST /bi/admin/mmt/home/todo | 无 | @RoleLimit(client = {AccountEnum.Client.MMT_CHANNEL}) | MmtHomeService#todo → BiCache(bi:mmt:home:v1:todo:\<业务日期\>, todoCacheTtl) → MmtHomeTodoDomain#todo → MmtHomeCurrentValueApi 四项只读计数 | 2026-12-16(源码核实) |
| MQ 消费者 | AiGenerateBiConsumer | tag=ai:generate, group=ai-generate-bi-message | BiAiGenerateEvent(bizType/taskNo/accountId/modelId/scene/quantity/occurredAt) | 无 | AdminEventDomain#onAiGenerate → AiOverviewDO(调用次数+1) | 2026-11-25(源码核实) |
| MQ 消费者 | AiTaskFinishBiConsumer | tag=ai:task:finish, group=ai-task-finish-bi-message | BiAiTaskFinishEvent(taskNo/accountId/scene/quantity/finishTime) | 无 | AdminEventDomain#onAiTaskFinish → AiOverviewDO(生成内容数量 +quantity, 仅生图/生视频) | 2026-11-25(源码核实) |
| MQ 消费者 | VideoMaterialCreatedBiConsumer | tag=material:create, group=material-create-bi-message | BiVideoMaterialCreatedEvent | 无 | VideoMaterialEventDomain#onMaterialCreated → VideoMaterialDO.materialCount +1 | 2026-11-23 sync / impact VideoMaterialEventDomainImpl |
| MQ 消费者 | VideoMaterialRelationCreatedBiConsumer | tag=material:relation:create, group=material-relation-create-bi-message | BiVideoMaterialRelationCreatedEvent(materialId/bizId) | 无 | VideoMaterialEventDomain#onRelationsCreated → 每关系 VideoMaterialDO.relationCount +1 | 2026-11-23 sync / impact VideoMaterialEventDomainImpl |
| MQ 消费者 | VideoReferenceCreatedBiConsumer | tag=video:reference:create, group=video-reference-create-bi-message | BiVideoReferenceCreatedEvent | 无 | VideoMaterialEventDomain#onVideoReferenceCreated → VideoMaterialDO.videoReferenceCount +1 | 2026-11-23 sync / impact VideoMaterialEventDomainImpl |
| Job | DwsDayArchiveTask | XXL-JOB biDayArchive | 无 | 分布式锁 | 归档清单含 AiOverviewDO → dws_day_admin_ai_overview | 2026-10-20(源码核实) |

禁止使用猜测路径；新增入口后同步 SKILL.md 的端点表。
