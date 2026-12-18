CREATE TABLE `bi_store_display_store` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `store_name` varchar(128) NULL COMMENT '门店名称(添加时快照)',
  `executor` json NULL COMMENT '操作人信息',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_store_id`(`store_id`, `del_flag`) COMMENT '门店唯一(含逻辑删除标记, 删除行 del_flag=NULL 放行允许重选)'
) COMMENT = '门店展示配置-选中门店
一行 = 一个被选中参与指标演示累加的门店';

CREATE TABLE `bi_store_display_strategy` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `type_code` varchar(32) NOT NULL COMMENT '数据指标编码',
  `type_name` varchar(64) NULL COMMENT '数据指标名称',
  `enabled` tinyint NULL DEFAULT 1 COMMENT '启用状态(1 参与随机累加, 0 仅展示)',
  `demo_value` bigint NULL DEFAULT 0 COMMENT '当前累计演示值',
  `growth_value` int NULL DEFAULT 0 COMMENT '单次累加值',
  `sort` int NULL DEFAULT 0 COMMENT '排序号',
  `executor` json NULL COMMENT '操作人信息',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_type_code`(`type_code`) COMMENT '数据指标唯一'
) COMMENT = '门店展示配置-指标策略
一行 = 一个数据指标的演示累加策略, demo_value 由累加任务持续累加, 对所有选中门店生效';

CREATE TABLE `bi_store_display_pace` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `interval_seconds` int NULL DEFAULT 3 COMMENT '触发间隔秒数',
  `random_count` int NULL DEFAULT 3 COMMENT '每次随机累加的数据指标个数',
  `executor` json NULL COMMENT '操作人信息',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  PRIMARY KEY (`id`)
) COMMENT = '门店展示配置-累加节奏
单行 = 累加任务的触发节奏配置, 每 interval_seconds 秒随机累加 random_count 个指标';

INSERT INTO `bi_store_display_pace` (`id`, `interval_seconds`, `random_count`, `del_flag`)
VALUES (1, 3, 3, 0);
