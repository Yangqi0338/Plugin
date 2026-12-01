-- CCI 分销活动商品表增加铺货 SPU 行 ID 列 (任务 40)
-- 口径: goods_id = store_goods 主键 (渠道商维度铺货行), 与保存入参 GoodsItem.goodsId 同源
-- C 端活动专区 listByIds 由按活动商品行主键 (id) 定位改为按本列定位
-- 存量行 goods_id 为空, 活动编辑整体替换后补齐
-- 新列由 AutoTable 兜底加列, 本脚本供存量环境手工执行
ALTER TABLE `cci_activity_goods`
    ADD COLUMN `goods_id` BIGINT NULL COMMENT '铺货SPU行ID store_goods主键',
    ADD INDEX `auto_idx_goods_id` (`goods_id`);
