-- 关联表重命名 + 支付/分佣快照回填 (slug47 CCI 订单关联表升格)
-- 背景: OrderActivityDO 改名 CciActivityOrderRelationDO, 表名由 order_activity_relation 变更为
--       cci_activity_order_relation (AutoTable 推导: 类名 camelToUnderline 去 _d_o 后缀);
--       同时承接下单人/组合支付总金额/余额支付金额/CCI支付金额/分佣余额总额/分佣CCI总个数六快照列
--       (AutoTable 按 CciActivityOrderRelationDO 新字段自动加列);
--       分佣余额总额/分佣CCI总个数真源自订单表 (commission_balance_total/commission_cci_total) 移入本表,
--       订单表两列随后由 Base 脚本删除。
-- 执行顺序: ① 应用启动 (AutoTable 按新类名建 cci_activity_order_relation 新表, 新表为空壳仅带新列;
--           老表数据随本脚本 rename 并入)
--           ② 本脚本 rename 老表 + 回填支付/分佣快照
--           ③ Base 仓 sql/order/V1_0_1_0_261201172111557_A_order_订单表移除分佣总额列.sql 对账后删列
-- 注: 老表名按 slug46 脚本记账为 order_activity_relation; 若库内实为 order_activity
--     (slug46 前 DO 推导名), 将下方 RENAME 源表名替换为实际表名后执行。
-- 回滚: rename 反向执行即可; 订单表两列删列后回滚需从备份恢复 (见 Base 脚本备份语句)。

-- ① AutoTable 已按新名建空表, rename 前让位 (先核对行数, 非空说明执行顺序错误, 停下排查, 禁止继续)
SELECT COUNT(*) AS new_table_rows_before_rename FROM `cci_activity_order_relation`;
DROP TABLE `cci_activity_order_relation`;

-- ② 重命名老表 (存量数据整表保留)
RENAME TABLE `order_activity_relation` TO `cci_activity_order_relation`;

-- ③ 回填下单人 (AutoTable 建列后为 NULL, 真源订单表 member_id, 仅补 NULL 值, 幂等)
UPDATE `cci_activity_order_relation` r
JOIN `order` o ON r.`order_id` = o.`id`
SET r.`reporter_account_id` = o.`member_id`
WHERE r.`reporter_account_id` IS NULL AND o.`member_id` IS NOT NULL;

-- ④ 回填组合支付总金额 (AutoTable 建列后默认 0, 真源订单表 pay_amount, 仅补 0 值, 幂等)
UPDATE `cci_activity_order_relation` r
JOIN `order` o ON r.`order_id` = o.`id`
SET r.`pay_amount` = o.`pay_amount`
WHERE r.`pay_amount` = 0 AND o.`pay_amount` > 0;

-- ⑤ 回填余额支付金额 (AutoTable 建列后默认 0, 真源订单表 balance_pay_amount, 仅补 0 值, 幂等)
UPDATE `cci_activity_order_relation` r
JOIN `order` o ON r.`order_id` = o.`id`
SET r.`balance_pay_amount` = o.`balance_pay_amount`
WHERE r.`balance_pay_amount` = 0 AND o.`balance_pay_amount` > 0;

-- ⑥ 回填 CCI 支付金额 (AutoTable 建列后默认 0, 真源订单表 cci_pay_amount, 仅补 0 值, 幂等)
UPDATE `cci_activity_order_relation` r
JOIN `order` o ON r.`order_id` = o.`id`
SET r.`cci_pay_amount` = o.`cci_pay_amount`
WHERE r.`cci_pay_amount` = 0 AND o.`cci_pay_amount` > 0;

-- ⑦ 回填分佣总额 (AutoTable 建列后默认 0, 真源订单表 commission_balance_total/commission_cci_total,
--    仅补 0 值, 幂等; 执行后订单表两列方可删除)
UPDATE `cci_activity_order_relation` r
JOIN `order` o ON r.`order_id` = o.`id`
SET r.`commission_balance_total` = o.`commission_balance_total`,
    r.`commission_cci_total` = o.`commission_cci_total`
WHERE r.`commission_balance_total` = 0 AND r.`commission_cci_total` = 0
  AND (o.`commission_balance_total` > 0 OR o.`commission_cci_total` > 0);

-- ⑧ 对账: 各 backfill_count 应等于对应 source_count, 不等则停下排查, 禁止通知 Base 侧删列
SELECT
    (SELECT COUNT(*) FROM `order` o JOIN `cci_activity_order_relation` r ON o.`id` = r.`order_id`
      WHERE o.`member_id` IS NOT NULL AND r.`reporter_account_id` IS NULL)                AS orderer_miss_count,
    (SELECT COUNT(*) FROM `order` o JOIN `cci_activity_order_relation` r ON o.`id` = r.`order_id`
      WHERE o.`pay_amount` > 0 AND r.`pay_amount` = 0)                                    AS pay_miss_count,
    (SELECT COUNT(*) FROM `order` o JOIN `cci_activity_order_relation` r ON o.`id` = r.`order_id`
      WHERE o.`balance_pay_amount` > 0 AND r.`balance_pay_amount` = 0)                    AS balance_miss_count,
    (SELECT COUNT(*) FROM `order` o JOIN `cci_activity_order_relation` r ON o.`id` = r.`order_id`
      WHERE o.`cci_pay_amount` > 0 AND r.`cci_pay_amount` = 0)                            AS cci_pay_miss_count,
    (SELECT COUNT(*) FROM `order` o JOIN `cci_activity_order_relation` r ON o.`id` = r.`order_id`
      WHERE (o.`commission_balance_total` > 0 OR o.`commission_cci_total` > 0)
        AND r.`commission_balance_total` = 0 AND r.`commission_cci_total` = 0)            AS commission_miss_count;
