-- CCI 活动月账单表结构 (slug48 月度账单支撑, 一月一活动类型一行)
-- 背景: CCI 活动订单按结算周期 (自然月) 汇总的全局单账单, 承接订单数/商品数/人数/项目月营收
--       增量累加与销售总业绩/分红比例/预结算分红/调整营收/实际结算分红回填。
-- 幂等: CREATE TABLE IF NOT EXISTS, 表已存在时跳过 (列差异由 AutoTable 启动按 DO 比对补齐);
--       唯一键 uk_month_activity (bill_month, activity_type, del_flag) 与 DO @TableIndexes 对齐。
-- 回滚: 新表无存量依赖, DROP TABLE 即可 (有数据后回滚需先备份)。
CREATE TABLE IF NOT EXISTS `cci_activity_month_bill` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `bill_month` varchar(10) NOT NULL COMMENT '结算周期(yyyy-MM, 如 2026-11)',
  `activity_type` int NOT NULL COMMENT '账单活动类型(1=CCI分销)',
  `settle_order_count` int NULL DEFAULT 0 COMMENT '结算订单数',
  `settle_goods_count` int NULL DEFAULT 0 COMMENT '结算商品数(结算周期内关联表 spu_id 去重口径)',
  `settle_user_count` int NULL DEFAULT 0 COMMENT '结算人数(结算周期内关联表 reporter_account_id 去重口径)',
  `total_sales_amount` decimal(12,2) NULL DEFAULT 0 COMMENT '销售总业绩(=Σ各团队业绩(个人业绩+直推业绩合计), 团队业绩占比分母, 月度任务回填)',
  `project_revenue` decimal(12,2) NULL DEFAULT 0 COMMENT '项目月营收(结算周期内关联表 goods_amount 求和)',
  `dividend_ratio` decimal(7,2) NULL COMMENT '分红比例(月度任务回填时的活动配置快照, 百分数)',
  `pre_settle_dividend` decimal(12,2) NULL COMMENT '预结算分红(= 项目月营收 × 分红比例, 月度任务回填)',
  `adjusted_revenue` decimal(12,2) NULL COMMENT '调整项目月营收(运营录入的调整后最终值, 待结算为空)',
  `actual_settle_dividend` decimal(12,2) NULL COMMENT '实际结算分红(= 调整项目月营收 × 分红比例, 结算确认后回填)',
  `state` int NULL COMMENT '账单状态(0=待结算, 1=已结算)',
  `settle_time` datetime NULL COMMENT '结算时间',
  `executor` json NULL COMMENT '操作人信息',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_month_activity` (`bill_month`, `activity_type`, `del_flag`)
) COMMENT = 'CCI活动月账单(一月一活动类型一行)';
