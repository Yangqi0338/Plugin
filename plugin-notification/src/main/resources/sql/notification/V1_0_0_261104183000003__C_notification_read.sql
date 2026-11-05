CREATE TABLE `notification_read` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `notification_id` bigint NULL COMMENT 'notificationId',
  `account_id` bigint NULL COMMENT 'accountId',
  `identity` int NULL COMMENT 'identity',
  `read_time` datetime NULL COMMENT '已读时间',
  `executor` json NULL COMMENT '操作人信息',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `notification_account_identity`(`notification_id`, `account_id`, `identity`),
  INDEX `account_identity`(`account_id`, `identity`)
) COMMENT = 'NotificationReadDO表';
