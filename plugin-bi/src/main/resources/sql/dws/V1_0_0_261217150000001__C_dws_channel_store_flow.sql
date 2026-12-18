-- 门店经营数据流宽表 (实时表当天 + 日表归档, 四件套注册见 DwsDayArchiveTask.WIDE_TABLES)
CREATE TABLE `dws_realtime_channel_store_flow` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `store_id` bigint NULL COMMENT '归属门店 id (主体隔离 = 渠道商 user_id + 门店双维度)',
  `flow_type` varchar(64) NULL COMMENT '流量指标类型 (12 项指标的 flow 维度, 落库为枚举 name)',
  `object_id` varchar(255) NULL COMMENT '去重主体标识 (UV 类 = 访客账号, PV/计数类为 null)',
  `count` int NULL COMMENT '增量 (事实级写入恒为 1, 聚合口径按 SUM)',
  `client` varchar(64) NULL COMMENT '统计所属端[admin平台端,partner服务商端,channel渠道商端,supplier供应商端,mmt_channel脉脉通渠道商端,user用户端]',
  `user_id` bigint NULL COMMENT '用户ID(如果统计到用户粒度)',
  `event_type` varchar(64) NULL COMMENT '事件类型(枚举)',
  `event_time` datetime NULL COMMENT '事件时间',
  `fact_id` bigint NULL COMMENT '事实单据主键(明细追溯)',
  `event_id` varchar(255) NULL COMMENT '事件ID(幂等键)(唯一索引)',
  PRIMARY KEY (`id`),
  INDEX `auto_idx_event_time_id`(`event_time`, `id`),
  INDEX `auto_idx_user_id`(`user_id`),
  UNIQUE INDEX `auto_idx_event_id`(`event_id`) COMMENT '事件ID(幂等键)'
) COMMENT = 'StoreFlow实时宽表';

CREATE TABLE `dws_day_channel_store_flow` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `biz_date` date NOT NULL COMMENT '业务日期(归档分区)',
  `store_id` bigint NULL COMMENT '归属门店 id (主体隔离 = 渠道商 user_id + 门店双维度)',
  `flow_type` varchar(64) NULL COMMENT '流量指标类型 (12 项指标的 flow 维度, 落库为枚举 name)',
  `object_id` varchar(255) NULL COMMENT '去重主体标识 (UV 类 = 访客账号, PV/计数类为 null)',
  `count` int NULL COMMENT '增量 (事实级写入恒为 1, 聚合口径按 SUM)',
  `client` varchar(64) NULL COMMENT '统计所属端[admin平台端,partner服务商端,channel渠道商端,supplier供应商端,mmt_channel脉脉通渠道商端,user用户端]',
  `user_id` bigint NULL COMMENT '用户ID(如果统计到用户粒度)',
  `event_type` varchar(64) NULL COMMENT '事件类型(枚举)',
  `event_time` datetime NULL COMMENT '事件时间',
  `fact_id` bigint NULL COMMENT '事实单据主键(明细追溯)',
  `event_id` varchar(255) NULL COMMENT '事件ID(幂等键)(唯一索引)',
  PRIMARY KEY (`id`),
  INDEX `auto_idx_biz_date`(`biz_date`),
  INDEX `auto_idx_event_time_id`(`event_time`, `id`),
  INDEX `auto_idx_user_id`(`user_id`),
  UNIQUE INDEX `auto_idx_event_id`(`event_id`) COMMENT '事件ID(幂等键)'
) COMMENT = 'StoreFlow日宽表';
