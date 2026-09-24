CREATE TABLE `app_page` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `name` varchar(255) NULL COMMENT 'name',
  `front_route` varchar(255) NULL COMMENT 'frontRoute',
  `back_route` varchar(255) NULL COMMENT 'backRoute',
  `page_type` varchar(9) NULL COMMENT 'pageType[HOME_PAGE首页]',
  `executor` json NULL COMMENT '操作人信息',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  INDEX `auto_idx_app_page_name`(`name`) COMMENT 'name',
  INDEX `auto_idx_app_page_page_type`(`page_type`) COMMENT 'pageType'
) COMMENT = 'AppPageDO表';
