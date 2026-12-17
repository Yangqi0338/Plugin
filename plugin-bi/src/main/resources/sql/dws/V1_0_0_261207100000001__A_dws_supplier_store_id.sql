-- 供应商交易/买家宽表补门店归属维度 (门店级查询按 store_id 过滤, 供应商级汇总不过滤; UV 唯一键扩门店段支持同买家跨门店各记一行)
ALTER TABLE
  `dws_realtime_supplier_trade`
ADD
  COLUMN `store_id` bigint NULL COMMENT '归属门店(支付/退款/发货明细的门店归属, 门店级查询按此过滤, 供应商级汇总不过滤)' AFTER `channel_id`;

ALTER TABLE
  `dws_day_supplier_trade`
ADD
  COLUMN `store_id` bigint NULL COMMENT '归属门店(支付/退款/发货明细的门店归属, 门店级查询按此过滤, 供应商级汇总不过滤)' AFTER `channel_id`;

ALTER TABLE
  `dws_realtime_supplier_uv`
ADD
  COLUMN `store_id` bigint NULL COMMENT '归属门店(买家成交/访问所在门店, 同一买家在不同门店各记一行)' AFTER `object_id`,
DROP INDEX `auto_idx_user_stat_event_object`,
ADD
  UNIQUE INDEX `auto_idx_user_stat_event_object_store`(`user_id`, `stat_date`, `event_type`, `object_id`, `store_id`);

ALTER TABLE
  `dws_day_supplier_uv`
ADD
  COLUMN `store_id` bigint NULL COMMENT '归属门店(买家成交/访问所在门店, 同一买家在不同门店各记一行)' AFTER `object_id`,
DROP INDEX `auto_idx_user_stat_event_object`,
ADD
  UNIQUE INDEX `auto_idx_user_stat_event_object_store`(`user_id`, `stat_date`, `event_type`, `object_id`, `store_id`);
