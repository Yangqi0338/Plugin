-- 下线动态表冗余列: 无隐藏行改造后全表仅存可见展示行/汇总行,
-- visible 恒为 true 失去过滤意义; kind 与 event_type 策略一一对应(逐条=ITEM/汇总=STAT), 可由枚举推导
-- 先删旧口径隐藏原始行, 再删列, 顺序不可颠倒(否则存量隐藏行会在查询侧现形)
DELETE FROM notification_dynamic
WHERE kind = 1 AND visible = 0;

ALTER TABLE `notification_dynamic`
  DROP INDEX `visible_biz_time`,
  DROP INDEX `type_date_kind`,
  DROP COLUMN `kind`,
  DROP COLUMN `visible`,
  ADD INDEX `biz_time`(`biz_time`),
  ADD INDEX `type_date`(`event_type`, `event_date`);
