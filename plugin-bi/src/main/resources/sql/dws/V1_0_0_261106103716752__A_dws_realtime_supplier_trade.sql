ALTER TABLE
  `dws_realtime_supplier_trade`
ADD
  COLUMN `channel_id` bigint NULL COMMENT '渠道商ID(支付成功订单的分销来源)' AFTER `supplier_order_id`;
