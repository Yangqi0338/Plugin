CREATE TABLE `dws_day_channel_tenant_supplier` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `biz_date` date NOT NULL COMMENT '业务日期',
  `supplier_id` bigint NULL COMMENT '供应商账号ID',
  `goods_count` bigint NULL COMMENT '售出商品件数',
  `trade_amount` bigint NULL COMMENT '成交金额(分)',
  `client` varchar(64) NULL COMMENT '统计端[admin平台端,partner服务商端,channel渠道商端,supplier供应商端,mmt_channel脉脉通渠道商端,user用户端]',
  `user_id` bigint NULL COMMENT '用户ID(渠道账号ID)',
  `event_type` varchar(64) NULL COMMENT '事件类型(枚举)',
  `event_time` datetime NULL COMMENT '事件时间',
  `fact_id` bigint NULL COMMENT '事实主键ID(订单ID)',
  `event_id` varchar(255) NULL COMMENT '事件ID(数据库级幂等键)',
  PRIMARY KEY (`id`),
  INDEX `auto_idx_biz_date`(`biz_date`),
  INDEX `auto_idx_user_id`(`user_id`),
  INDEX `auto_idx_supplier_id`(`supplier_id`),
  UNIQUE INDEX `auto_idx_event_id`(`event_id`)
) COMMENT = '租户供应商统计日宽表';
