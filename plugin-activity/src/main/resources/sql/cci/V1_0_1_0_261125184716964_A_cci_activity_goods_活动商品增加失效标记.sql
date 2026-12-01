-- CCI 分销活动商品表增加失效标记列 (任务 27)
-- 口径: 1 正常 / 0 失效, 商品在架联动 (下架置 0, 重新上架恢复 1), 与 state 人工移除解耦
-- 存量行默认 1 正常; 新列由 AutoTable 兜底加列, 本脚本供存量环境手工执行
ALTER TABLE `cci_activity_goods`
    ADD COLUMN `valid_flag` TINYINT NOT NULL DEFAULT 1 COMMENT '失效标记 1正常 0失效(商品下架联动)';
