# plugin-notification 模块架构规则

全局架构规则见主管层；本文件只登记本模块补充约束。新增约束须先以 CodeGraph 证实依赖方向，再在此记录。

- 文章只经 `biz-content-facade` 的 `ArticleFacade` 读取（`infrastructure/adapt/api/ArticleApiImpl`），不得依赖 biz-content 的 domain / infrastructure。
- SSE 连接表、心跳与 Redis 主题监听属入口适配，只放 `action/stream`；domain 仅见 `NotificationPushApi` 端口，不得 import Redisson / Servlet。
- 可见性规则只有两处实现且须一致：DAO XML `visibleCondition`（列表、计数、单条、全部已读）与 `domain/service/NotificationVisibility`（SSE 内存判定），改一处必须同步另一处并补测试。
- 类别扩展：提醒（REMIND）入口在 `action/mq`，预警（WARNING）入口在 `application/warning`，均复用 `NotificationDomain` 落库与收件链路，不另建收件表。
