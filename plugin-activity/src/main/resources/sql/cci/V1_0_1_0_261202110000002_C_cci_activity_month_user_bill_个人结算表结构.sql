-- CCI 活动月账单个人结算表结构 (slug48 月度账单支撑, 一人一月一行)
-- 背景: 月度任务按结算周期 (自然月) 以下单人为 key 汇总的活动订单业绩与分红占比,
--       承接个人/直推/团队业绩、团队占比、预结算与实际结算 CCI 及入账状态。
-- 幂等: CREATE TABLE IF NOT EXISTS, 表已存在时跳过 (列差异由 AutoTable 启动按 DO 比对补齐);
--       唯一键 uk_month_account (bill_month, account_id, del_flag) 与 DO @TableIndexes 对齐。
-- 回滚: 新表无存量依赖, DROP TABLE 即可 (有数据后回滚需先备份)。
CREATE TABLE IF NOT EXISTS `cci_activity_month_user_bill` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `bill_id` bigint NULL COMMENT '月账单ID(关联 cci_activity_month_bill.id, 逻辑外键不约束)',
  `bill_month` varchar(10) NOT NULL COMMENT '结算周期(yyyy-MM, 如 2026-11)',
  `account_id` bigint NOT NULL COMMENT '账号ID(下单人或其邀请链上的直接上级, 团队业绩归属人)',
  `personal_amount` decimal(12,2) NULL DEFAULT 0 COMMENT '个人业绩(结算周期内本人下单的订单商品金额合计)',
  `direct_amount` decimal(12,2) NULL DEFAULT 0 COMMENT '直推业绩(结算周期内直接下级下单的订单商品金额合计)',
  `team_amount` decimal(12,2) NULL DEFAULT 0 COMMENT '团队业绩(= 个人业绩 + 直推业绩)',
  `team_ratio` decimal(7,4) NULL COMMENT '团队业绩占比(= 团队业绩 / 月总销售业绩, 存小数, 4 位精度)',
  `pre_settle_cci` decimal(12,2) NULL DEFAULT 0 COMMENT '预结算CCI(= 项目月营收 × 分红比例 × 团队业绩占比, 月度任务回填)',
  `actual_settle_cci` decimal(12,2) NULL COMMENT '实际结算CCI(结算确认后按占比重算回填, 待结算为空)',
  `entry_state` int NULL COMMENT '入账状态(0=待入账, 1=已入账)',
  `executor` json NULL COMMENT '操作人信息',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_month_account` (`bill_month`, `account_id`, `del_flag`)
) COMMENT = 'CCI活动月账单个人结算(一人一月一行)';
