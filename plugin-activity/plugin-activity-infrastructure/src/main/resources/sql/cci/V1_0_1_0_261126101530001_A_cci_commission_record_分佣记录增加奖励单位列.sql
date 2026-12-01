-- CCI 分佣记录表增加奖励单位列 (任务 32)
-- 口径: commission_unit 1=百分比 / 2=固定值, cci_unit 同; 记录行冗余发放时活动配置的单位, 便于对账追溯
-- 存量行口径: 佣金 1=百分比 (原 commissionRate 即百分比), CCI 2=固定值 (原 cciAmount 即固定个数), 与历史计算语义一致
-- 新列由 AutoTable 兜底加列, 本脚本供存量环境手工执行
ALTER TABLE `cci_commission_record`
    ADD COLUMN `commission_unit` TINYINT NOT NULL DEFAULT 1 COMMENT '佣金奖励单位 1百分比 2固定值',
    ADD COLUMN `cci_unit` TINYINT NOT NULL DEFAULT 2 COMMENT 'CCI奖励单位 2固定值 1百分比';

-- 佣金奖励值在 FIXED 单位下存固定金额 (元), 原 decimal(5,2) 上限 999.99 不够, 放宽到 decimal(10,2)
ALTER TABLE `cci_commission_record`
    MODIFY COLUMN `commission_rate` DECIMAL(10,2) NULL COMMENT '佣金奖励值 (百分比数或固定金额)';
