CREATE TABLE `notification_dynamic_config` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `type_code` varchar(32) NULL COMMENT '类型编码(DynamicEnum.Type 编码字符串,唯一)',
  `enabled` bit NULL COMMENT '是否启用(缺行默认启用)',
  `remark` varchar(255) NULL COMMENT '备注',
  `executor` json NULL COMMENT '操作人信息',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `type_code`(`type_code`)
) COMMENT = 'DynamicConfigDO表';
