# 入口目录

维护本单元已经 CodeGraph 确认的 HTTP Controller、消息消费者、定时任务和 RPC/Facade 入口。

| 类型 | 类/处理器 | Endpoint/Topic/Job | 输入 | 身份/权限 | 下游 | CodeGraph 查询日期 |
|---|---|---|---|---|---|---|
| HTTP | NotificationAdminController | POST /admin/notification/{page,create,update,detail/{id},delete/{id},publish/{id},revoke/{id}} | NotificationAdminQuery / NotificationReq / 路径 id | @RoleLimit(client=ADMIN) | NotificationDomain | 2026-11-04(源码核实) |
| HTTP | NotificationInboxController | POST /notification/{page,unread-count,detail/{id},read-all} | NotificationInboxQuery / NotificationReadAllReq / 路径 id | 登录态 | NotificationInboxDomain | 2026-11-04(源码核实) |
| HTTP(SSE) | NotificationStreamController | GET /notification/stream | 无 | 登录态 | SseConnectionRegistry | 2026-11-04(源码核实) |
| MQ(生产者装饰器) | MarqueeDynamicProducer | tags `blockchain:on` / `blockchain:verify` / `ai:task:finish` | 已发送消息体 | 无（内部事件） | DynamicDomain#collectOnChain/collectVerify/collectAi → notification_dynamic | 2026-11-24(源码核实) |
| Redis 主题 | NotificationTopicListener | RTopic notification:published | 通知ID | 无 | NotificationDomain#get/targets → SseConnectionRegistry#broadcast | 2026-11-04(源码核实) |

禁止使用猜测路径；新增入口后同步 SKILL.md 的端点表。
