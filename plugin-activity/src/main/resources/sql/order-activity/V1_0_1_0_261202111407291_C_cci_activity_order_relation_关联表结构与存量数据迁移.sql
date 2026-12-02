-- CCI 活动订单关联表结构与存量数据迁移 (slug46/47 整合发布稿)
-- 背景: 订单表活动快照列 (settle_node/refund_limit_list) 与活动归属 (activity_id/activity_no) 迁出,
--       本表承接 CCI 订单的下单人/支付快照 (组合支付总额/余额/CCI 实付)/商品口径 (goods_amount/spu_id)
--       与分佣总额记录; 订单表只留 ext_column1 (1=普通, 2=CCI活动) + ext_column2 (活动ID) 两泛化扩展列,
--       旧活动列由同目录配套脚本删除。
-- 执行顺序: ① 本脚本建表语句 (或应用启动 AutoTable 按 CciActivityOrderRelationDO 建表, 二者幂等共存)
--           ② 本脚本迁移存量数据 → ③ 对账语句全过 → ④ 同目录
--           V1_0_1_0_261202111407292_U_order_扩展列回填与活动旧列清理.sql (回填 ext 列并对账后删旧列)
-- 幂等: 建表 IF NOT EXISTS; 迁移按 order_id NOT EXISTS 跳过已迁移行, 可重复执行;
--       发布后新活动订单由支付事件绑定写入 (雪花ID), 与本脚本按 order_id 互斥不冲突。
-- 时间列: create_time/update_time 取订单表时间 — 月度账单结算窗口按关联表 create_time 过滤,
--         迁移行不落时间会被窗口聚合/扫描漏掉 (存量单进不了月度重算)。
-- 回滚: 关联表为增量新表, 迁移数据可 TRUNCATE 清空重跑; 订单表删列执行前旧列仍在,
--       删列后回滚需从 292 脚本头部备份表恢复。
-- 迁移窗口: 启动冒烟后立即执行并完成对账, 再开放/验证活动流量; 窗口内存量单的节点分佣事件
--           会因关联缺失而迟发, 迁移完成后恢复正常。

-- ① 建表 (列/索引与 CciActivityOrderRelationDO 对齐, 已存在则跳过)
CREATE TABLE IF NOT EXISTS `cci_activity_order_relation` (
  `id` bigint NOT NULL COMMENT '主键ID(迁移行复用订单ID, 一行一订单)',
  `order_id` bigint NULL COMMENT '订单ID',
  `activity_id` bigint NULL COMMENT '活动ID',
  `activity_no` varchar(64) NULL COMMENT '活动编号(追溯用)',
  `order_no` varchar(64) NULL COMMENT '订单号(月账单订单明细展示用, 真源在订单表)',
  `reporter_account_id` bigint NULL COMMENT '下单人账号ID(分佣追代起点, generation 0 受益人)',
  `settle_node` int NULL COMMENT '结算节点(分佣触发节点快照, 到达对应节点时发放分佣)',
  `refund_limit_list` varchar(255) NULL COMMENT '售后限制项集合(活动售后限制勾选项快照, 逗号分隔)',
  `pay_amount` bigint NULL DEFAULT 0 COMMENT '组合支付总金额(订单应付总额快照, 分)',
  `balance_pay_amount` bigint NULL DEFAULT 0 COMMENT '余额支付金额(余额科目实付快照, 分)',
  `cci_pay_amount` bigint NULL DEFAULT 0 COMMENT 'CCI支付金额(实扣真源在订单表 cci_pay_amount, 本表为追溯快照, 分)',
  `goods_amount` bigint NULL DEFAULT 0 COMMENT '订单商品金额(月账单项目月营收口径, 分)',
  `spu_id` bigint NULL COMMENT '商品SPU ID(月账单结算商品数去重口径; 订单表 spu_id 为字符串冗余, 迁移时转数值)',
  `commission_balance_total` bigint NULL DEFAULT 0 COMMENT '分佣余额总额(分佣发放后回填, 分)',
  `commission_cci_total` bigint NULL DEFAULT 0 COMMENT '分佣CCI总个数(分佣发放后回填, 分)',
  `executor` json NULL COMMENT '操作人信息',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_id` (`order_id`, `del_flag`)
) COMMENT = 'CCI活动订单关联(一行一订单)';

-- ② 迁移存量活动订单数据 (真源 = 订单表旧活动列, 仅 activity_id 非空行; 已迁移行跳过)
INSERT INTO `cci_activity_order_relation`
    (`id`, `order_id`, `activity_id`, `activity_no`, `order_no`, `reporter_account_id`,
     `settle_node`, `refund_limit_list`,
     `pay_amount`, `balance_pay_amount`, `cci_pay_amount`, `goods_amount`, `spu_id`,
     `commission_balance_total`, `commission_cci_total`, `create_time`, `update_time`, `del_flag`)
SELECT o.`id`, o.`id`, o.`activity_id`, o.`activity_no`, o.`order_no`, o.`member_id`,
       o.`settle_node`, o.`refund_limit_list`,
       IFNULL(o.`pay_amount`, 0), IFNULL(o.`balance_pay_amount`, 0), IFNULL(o.`cci_pay_amount`, 0),
       IFNULL(o.`goods_amount`, 0), CAST(o.`spu_id` AS UNSIGNED),
       IFNULL(o.`commission_balance_total`, 0), IFNULL(o.`commission_cci_total`, 0),
       IFNULL(o.`create_time`, NOW()), IFNULL(o.`update_time`, NOW()), 0
FROM `order` o
WHERE o.`activity_id` IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM `cci_activity_order_relation` r
                   WHERE r.`order_id` = o.`id` AND r.`del_flag` = 0);

-- ③ 对账: source_count 应等于 backfill_count, 各 miss_count 应为 0, 不符则停下排查, 禁止通知 Base 侧删列
SELECT
    (SELECT COUNT(*) FROM `order` WHERE `activity_id` IS NOT NULL)                          AS source_count,
    (SELECT COUNT(*) FROM `cci_activity_order_relation` r
      JOIN `order` o ON r.`order_id` = o.`id` WHERE o.`activity_id` IS NOT NULL)            AS backfill_count,
    (SELECT COUNT(*) FROM `order` o JOIN `cci_activity_order_relation` r ON r.`order_id` = o.`id`
      WHERE o.`member_id` IS NOT NULL AND r.`reporter_account_id` IS NULL)                  AS orderer_miss_count,
    (SELECT COUNT(*) FROM `order` o JOIN `cci_activity_order_relation` r ON r.`order_id` = o.`id`
      WHERE o.`settle_node` IS NOT NULL AND r.`settle_node` IS NULL)                        AS settle_node_miss_count,
    (SELECT COUNT(*) FROM `order` o JOIN `cci_activity_order_relation` r ON r.`order_id` = o.`id`
      WHERE o.`pay_amount` > 0 AND r.`pay_amount` = 0)                                      AS pay_miss_count,
    (SELECT COUNT(*) FROM `order` o JOIN `cci_activity_order_relation` r ON r.`order_id` = o.`id`
      WHERE o.`balance_pay_amount` > 0 AND r.`balance_pay_amount` = 0)                      AS balance_miss_count,
    (SELECT COUNT(*) FROM `order` o JOIN `cci_activity_order_relation` r ON r.`order_id` = o.`id`
      WHERE o.`cci_pay_amount` > 0 AND r.`cci_pay_amount` = 0)                              AS cci_pay_miss_count,
    (SELECT COUNT(*) FROM `order` o JOIN `cci_activity_order_relation` r ON r.`order_id` = o.`id`
      WHERE o.`goods_amount` > 0 AND r.`goods_amount` = 0)                                  AS goods_miss_count,
    (SELECT COUNT(*) FROM `order` o JOIN `cci_activity_order_relation` r ON r.`order_id` = o.`id`
      WHERE (o.`commission_balance_total` > 0 OR o.`commission_cci_total` > 0)
        AND r.`commission_balance_total` = 0 AND r.`commission_cci_total` = 0)              AS commission_miss_count;
