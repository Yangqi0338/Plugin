-- CCI 活动商品表删除三列废弃列 (任务 40)
-- goods_snapshot: slug 35 已去快照 (展示实时关联铺货侧), 数据已置空, 代码零读写
-- commission_cci / commission_unit: 商品行奖励仅保存写入零读取, C 端 CCI/佣金角标实际取活动第一代奖励配置 (calcSelfAward), 与商品行两列无关
ALTER TABLE `cci_activity_goods`
    DROP COLUMN `goods_snapshot`,
    DROP COLUMN `commission_cci`,
    DROP COLUMN `commission_unit`;
