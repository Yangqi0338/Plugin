ALTER TABLE
  `dws_realtime_supplier_uv` MODIFY COLUMN `metric_type` varchar(255) NULL COMMENT '去重口径[PAY_BUYER买家]',
  MODIFY COLUMN `object_id` varchar(255) NULL COMMENT '买家账号(不含明文个人信息)';
