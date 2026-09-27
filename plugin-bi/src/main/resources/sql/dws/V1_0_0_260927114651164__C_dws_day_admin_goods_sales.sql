CREATE TABLE `dws_day_admin_goods_sales` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `biz_date` date NOT NULL COMMENT '业务日期',
  `sku_order_id` bigint NULL COMMENT 'SKU 订单行主键',
  `spu_id` bigint NULL COMMENT '商品 SPU 主键',
  `sku_id` bigint NULL COMMENT '商品 SKU 主键',
  `supplier_id` bigint NULL COMMENT '供应商账号',
  `channel_id` bigint NULL COMMENT '渠道商账号',
  `sales_count` int NULL COMMENT '销量',
  `supply_amount` bigint NULL COMMENT '供货金额',
  `pay_amount` bigint NULL COMMENT 'C 端付款金额',
  `client` varchar(64) NULL COMMENT '统计所属端[admin平台端,partner服务商端,channel渠道商端,supplier供应商端,mmt_channel脉脉通渠道商端,user用户端]',
  `user_id` bigint NULL COMMENT '用户ID(如果统计到用户粒度)',
  `event_type` varchar(64) NULL COMMENT '事件类型(枚举)',
  `event_time` datetime NULL COMMENT '事件时间',
  `fact_id` bigint NULL COMMENT '事实单据主键(明细追溯)(取该事件对应的一笔业务事实主键(订单/售后单/结算单/工单/SPU/账号等),
渠道分润取来源结算单据标识, 供货售出取订单主键、供货退款取售后单主键;
早期消息缺失字段时为 null, 告警但继续写入, 不影响聚合口径;
与 eventId(幂等键, 生产端本地消息 id)语义不同)',
  `event_id` varchar(255) NULL COMMENT '事件ID(数据库级幂等键: 取生产端本地消息 id, 每张宽表该列唯一)(唯一索引名为 auto_idx_event_id)',
  PRIMARY KEY (`id`),
  INDEX `auto_idx_biz_date`(`biz_date`),
  INDEX `auto_idx_user_id`(`user_id`) COMMENT '用户ID(如果统计到用户粒度)',
  UNIQUE INDEX `auto_idx_event_id`(`event_id`) COMMENT '事件ID(数据库级幂等键: 取生产端本地消息 id, 每张宽表该列唯一)'
) COMMENT = 'GoodsSales日宽表';
