CREATE TABLE `app_market_reward_rule_template` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `name` varchar(64) NOT NULL COMMENT 'name',
  `config` json NULL COMMENT 'config',
  `executor` json NULL COMMENT '操作人信息',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `auto_idx_uk_name`(`name`, `del_flag`)
) COMMENT = 'AppMarketRewardRuleTemplateDO表';
