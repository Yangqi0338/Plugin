CREATE TABLE `bi_spu_tag_order_fact` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `order_id` bigint NOT NULL COMMENT '订单主键',
  `order_no` varchar(64) NULL COMMENT '交易单号',
  `spu_id` bigint NOT NULL COMMENT '平台原始商品主键',
  `biz_date` date NOT NULL COMMENT '支付日期，统计窗口归属',
  `ordered_count` int NOT NULL COMMENT '下单件数',
  `refunded_count` int NOT NULL COMMENT '已退款件数',
  `full_refund` int NOT NULL COMMENT '是否全额退款: 1 是, 0 否',
  `after_sale_status` int NOT NULL COMMENT '售后进行中: 1 是, 0 否',
  `after_sale_date` date NULL COMMENT '最近一次售后发起日期',
  `create_time` datetime NULL COMMENT '创建时间',
  `update_time` datetime NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  INDEX `auto_idx_idx_tag_fact_biz_date`(`biz_date`) COMMENT '支付日期，统计窗口归属',
  INDEX `auto_idx_idx_tag_fact_spu_date`(`spu_id`, `biz_date`),
  UNIQUE INDEX `auto_idx_uk_tag_fact_order_spu`(`order_id`, `spu_id`)
) COMMENT = 'SPU 统计标签订单事实

<p>一行 = 一笔订单的一个 SPU，支付时写入，退款与售后状态在后续事件中累计。
只服务标签计算，不进入 BI 看板宽表。</p>';
