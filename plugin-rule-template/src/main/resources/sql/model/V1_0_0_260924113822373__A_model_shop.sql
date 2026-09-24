ALTER TABLE
  `model_shop`
ADD
  COLUMN `store_num` int NULL COMMENT 'storeNum' AFTER `model_style_content_info`,
ADD
  COLUMN `use_store_num` int NULL COMMENT 'useStoreNum' AFTER `store_num`;
