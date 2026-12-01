-- CCI 分销活动商品表增加 CCI 奖励单位列 (任务 32)
-- 口径: 2=固定值 (展示原值个数, 存量默认) / 1=百分比 (按商品价折算展示个数)
-- 活动主档 cci_activity.awards 为 JSON 列不加列, 存量 JSON 缺单位字段由读侧兜底: 佣金 PERCENT / CCI FIXED
-- 新列由 AutoTable 兜底加列, 本脚本供存量环境手工执行
ALTER TABLE `cci_activity_goods`
    ADD COLUMN `commission_unit` TINYINT NOT NULL DEFAULT 2 COMMENT '商品CCI奖励单位 2固定值 1百分比';
