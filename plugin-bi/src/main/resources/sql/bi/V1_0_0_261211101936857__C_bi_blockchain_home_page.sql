CREATE TABLE `bi_blockchain_home_page_strategy` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `block` varchar(16) NULL COMMENT '策略块(TOP 上部 / BOTTOM 下部 / FOOTER 底部)',
  `type_code` varchar(32) NOT NULL COMMENT '数据类型(HomePageTypeEnum name)',
  `enabled` tinyint NULL COMMENT '启用状态(1 参与随机增长, 0 仅展示)',
  `demo_value` bigint NULL DEFAULT 0 COMMENT '当前累计演示值',
  `growth_value` int NULL DEFAULT 0 COMMENT '单次增长值',
  `sort` int NULL DEFAULT 0 COMMENT '排序号',
  `executor` json NULL COMMENT '操作人信息',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `auto_idx_bi_blockchain_home_page_strategy_type_code`(`type_code`) COMMENT '数据类型唯一'
) COMMENT = '知链数据展示策略项
一行 = 一个数据类型的演示增长策略, demo_value 由增长任务持续累加';

CREATE TABLE `bi_blockchain_home_page_block_config` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `block` varchar(16) NOT NULL COMMENT '策略块(TOP 上部 / BOTTOM 下部 / FOOTER 底部)',
  `interval_seconds` int NULL DEFAULT 0 COMMENT '触发间隔秒数(0 未配置不触发)',
  `random_count` int NULL DEFAULT 0 COMMENT '每次随机增长的数据类型个数',
  `executor` json NULL COMMENT '操作人信息',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `auto_idx_bi_blockchain_home_page_block_config_block`(`block`) COMMENT '策略块唯一'
) COMMENT = '知链数据展示策略块配置
一行 = 页面上部/下部/底部一块的触发节奏配置';
