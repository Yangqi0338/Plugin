ALTER TABLE
  `spu_work_table` MODIFY COLUMN `update_time` datetime NULL COMMENT '更新时间' AFTER `executor`,
  MODIFY COLUMN `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))' AFTER `update_time`;
