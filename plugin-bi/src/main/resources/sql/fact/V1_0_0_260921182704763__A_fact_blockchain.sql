ALTER TABLE
  `fact_blockchain` MODIFY COLUMN `client` varchar(11) NULL COMMENT 'client[admin平台端,partner服务商端,channel渠道商端,supplier供应商端,mmt_channel脉脉通渠道商端,user用户端]',
  MODIFY COLUMN `update_time` datetime NULL COMMENT '更新时间' AFTER `executor`,
  MODIFY COLUMN `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))' AFTER `update_time`;
