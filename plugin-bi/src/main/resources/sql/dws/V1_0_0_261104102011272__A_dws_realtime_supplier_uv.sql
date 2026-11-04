ALTER TABLE
  `dws_realtime_supplier_uv` MODIFY COLUMN `metric_type` varchar(255) NULL COMMENT '去重口径[PAY_BUYER买家,GOODS_VISIT访客,GOODS_CLICK点击人]';
