CREATE TABLE `dws_day_admin_learning_visit_uv` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `course_id` bigint NULL COMMENT '学习内容主键',
  `account_id` bigint NOT NULL COMMENT '访问人账号ID(生产端只投递登录访问, 不会为空)',
  `stat_date` varchar(255) NULL COMMENT '业务日 yyyy-MM-dd',
  `client` varchar(64) NULL COMMENT '统计所属端[admin平台端,partner服务商端,channel渠道商端,supplier供应商端,mmt_channel脉脉通渠道商端,user用户端]',
  `user_id` bigint NULL COMMENT '用户ID(如果统计到用户粒度)',
  `event_type` varchar(64) NULL COMMENT '事件类型(枚举)',
  `event_time` datetime NULL COMMENT '事件时间',
  `fact_id` bigint NULL COMMENT '事实单据主键(明细追溯)',
  `event_id` varchar(255) NULL COMMENT '事件ID(幂等键)',
  `biz_date` date NOT NULL COMMENT '业务日期(归档分区)',
  PRIMARY KEY (`id`),
  INDEX `auto_idx_biz_date`(`biz_date`) COMMENT '业务日期(归档分区)',
  INDEX `auto_idx_user_id`(`user_id`) COMMENT '用户ID(如果统计到用户粒度)',
  INDEX `auto_idx_course_stat_date`(`course_id`, `stat_date`),
  UNIQUE INDEX `auto_idx_event_id`(`event_id`) COMMENT '事件ID(幂等键)',
  UNIQUE INDEX `auto_idx_course_stat_account`(`course_id`, `stat_date`, `account_id`)
) COMMENT = 'LearningVisitUv日宽表';
