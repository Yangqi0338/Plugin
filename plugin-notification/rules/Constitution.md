# plugin-notification 业务红线

全局业务红线由主管层维护；本文件只登记本模块业务红线。每条红线必须写明触发条件、禁止行为和验证方式。

| 红线 | 触发条件 | 禁止行为 | 验证方式 |
|---|---|---|---|
| 接收方身份只取登录态 | 任一 `/notification/**` 接口 | 从请求体 / 参数读取 accountId、identity、client | `NotificationInboxController` 无身份入参；`NotificationInboxDomainImplTest` 缺身份抛异常 |
| 不可见即不存在 | 详情、已读访问不可见 / 未发布 / 已撤回通知 | 返回内容或写已读回执 | `NotificationInboxDomainImplTest` |
| 仅草稿可改 | 编辑、删除、发布 | 修改已发布或已撤回通知 | `NotificationDomainImplTest` |
| 通知正文来自文章 | 创建、编辑通知 | 接受自由文本正文 | `NotificationReq` 无正文字段；创建校验文章可见 |
| 推送不先于提交 | 发布通知 | 事务提交前或回滚后推送 | `NotificationDomainImplTest` 回滚场景 |
