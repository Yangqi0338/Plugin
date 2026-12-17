-- 订单表扩展列存量回填与活动旧列清理 (slug46/47 整合发布稿)
-- 背景: 订单表活动归属/快照迁出插件关联表 (cci_activity_order_relation), 订单表活动标记改为
--       两泛化扩展列: ext_column1 (1=普通, 2=CCI活动, AutoTable 按 OrderDO 建列 DEFAULT 1),
--       ext_column2 (活动ID, 普通单不存值); 旧活动列 (activity_id/activity_no/settle_node/
--       refund_limit_list/commission_balance_total/commission_cci_total) 迁移完成后删除。
--       cci_pay_amount/balance_pay_amount 两列保留订单表 (CCI 实扣/余额回填真源, 不迁不删)。
-- 执行顺序: ① 本脚本加列语句 (或应用启动 AutoTable 按 OrderDO 自动加列, 列已存在报 Duplicate column 跳过即可)
--           ② 同目录 V1_0_1_0_261202111407291_C_cci_activity_order_relation_关联表结构与存量数据迁移.sql
--              建表迁移并对账通过 → ③ 本脚本回填 ext 列 → ④ 对账一致后执行本脚本尾部删列语句。
-- AutoTable 行为: 本脚本负责加列 + 回填 + DROP 旧列, 与 AutoTable 按 OrderDO 建列幂等共存,
--                 旧活动列对应 DO 字段已删, AutoTable 不会重建。
-- 幂等: 回填仅补活动单 ext_column2 空值与 ext_column1 偏差, 可重复执行。
-- 回滚: 删列前旧列数据仍在, 删列后如需回滚从备份表恢复并回滚代码版本。
-- 备份 (删列前手工运行):
-- CREATE TABLE `order_activity_column_backup_261202` AS
--   SELECT `id`, `activity_id`, `activity_no`, `settle_node`, `refund_limit_list`,
--          `commission_balance_total`, `commission_cci_total` FROM `order`;

-- ⓪ 加列 (与 AutoTable 幂等共存, 列已存在报 Duplicate column 跳过即可; 类型与 OrderDO 一致)
ALTER TABLE `order`
  ADD COLUMN `ext_column1` INT    NOT NULL DEFAULT 1 COMMENT '扩展列1 订单类型: 1=普通订单, 2=CCI活动订单',
  ADD COLUMN `ext_column2` BIGINT NULL               COMMENT '扩展列2 活动ID: 普通单不存值, 活动单存活动ID' AFTER `ext_column1`;

-- ① 回填泛化扩展列 (存量活动单 ext_column1 补 2 / ext_column2 补活动ID; 普通单兜底补默认 1)
UPDATE `order`
SET `ext_column1` = 2,
    `ext_column2` = `activity_id`
WHERE `activity_id` IS NOT NULL
  AND (`ext_column2` IS NULL OR `ext_column1` <> 2);

UPDATE `order`
SET `ext_column1` = 1
WHERE `activity_id` IS NULL AND `ext_column1` IS NULL;

-- ② 对账: backfill_count 应等于 source_count, 不等则停下排查, 禁止继续删列
SELECT
    (SELECT COUNT(*) FROM `order` WHERE `activity_id` IS NOT NULL)                          AS source_count,
    (SELECT COUNT(*) FROM `order` WHERE `activity_id` IS NOT NULL AND `ext_column1` = 2
      AND `ext_column2` = `activity_id`)                                                    AS backfill_count,
    (SELECT COUNT(*) FROM `order` WHERE `activity_id` IS NULL AND `ext_column1` <> 1)       AS normal_miss_count;

-- ③ 删列 (Plugin 关联表迁移对账全过 + 本脚本对账一致后执行)
ALTER TABLE `order`
  DROP COLUMN `activity_id`,
  DROP COLUMN `activity_no`,
  DROP COLUMN `settle_node`,
  DROP COLUMN `refund_limit_list`,
  DROP COLUMN `commission_balance_total`,
  DROP COLUMN `commission_cci_total`;
