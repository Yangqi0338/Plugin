ALTER TABLE
  `store_style` MODIFY COLUMN `page_type` varchar(9) NULL COMMENT 'pageType[HOME_PAGE首页,HOME_PAGE首页]',
  MODIFY COLUMN `goods_id_list_str` varchar(255) NULL COMMENT 'goodsIdList',
ADD
  COLUMN `page_route_id_list_str` varchar(255) NULL COMMENT 'pageRouteIdList' AFTER `goods_id_list_str`,
ADD
  COLUMN `page_style_code_list_str` varchar(255) NULL COMMENT 'pageStyleCodeList' AFTER `page_route_id_list_str`;
