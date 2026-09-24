ALTER TABLE
  `store_style` MODIFY COLUMN `state` varchar(7) NULL COMMENT 'state[default默认,disable禁用,enable启用,active激活]',
  DROP INDEX `auto_idx_store_style_channel_id`;
