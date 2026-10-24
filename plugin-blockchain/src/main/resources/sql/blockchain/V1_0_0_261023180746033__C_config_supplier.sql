CREATE TABLE `config_supplier` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `supplier_id` bigint NULL COMMENT '供应商id',
  `blockchain_config` json NULL COMMENT '区块链上链开关配置',
  `executor` json NULL COMMENT '操作人信息',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  PRIMARY KEY (`id`),
  INDEX `auto_idx_config_supplier_supplier_id`(`supplier_id`) COMMENT '供应商id'
) COMMENT = '供应商区块链配置';
