ALTER TABLE
  `app_page` CHANGE COLUMN page_type `type` varchar(9) NULL COMMENT 'type[HOME_PAGE首页,HOME_PAGE首页]' AFTER `back_route`,
ADD
  COLUMN `show_type` varchar(5) NULL COMMENT 'showType[TEXT文字,IMAGE图片,VIDEO视频]' AFTER `type`,
ADD
  COLUMN `show_url` varchar(255) NULL COMMENT 'showUrl' AFTER `show_type`,
ADD
  COLUMN `style_code` varchar(255) NULL COMMENT 'styleCode' AFTER `show_url`,
  DROP INDEX `auto_idx_app_page_page_type`,
ADD
  INDEX `auto_idx_app_page_type`(`type`) COMMENT 'type',
ADD
  INDEX `auto_idx_app_page_style_code`(`style_code`) COMMENT 'styleCode';
