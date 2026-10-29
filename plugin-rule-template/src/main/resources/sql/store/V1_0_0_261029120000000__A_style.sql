-- 样式表新增商品 SPU 集合列：保存样式时由 goods_id_list 按渠道商映射，供样式发布按 SPU 判重
SET @has_table := (SELECT COUNT(*) FROM information_schema.TABLES
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'style');
SET @has_column := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'style' AND COLUMN_NAME = 'spu_id_list');
SET @ddl := IF(@has_table > 0 AND @has_column = 0,
  'ALTER TABLE `style` ADD COLUMN `spu_id_list` varchar(255) NULL COMMENT ''商品spu id集合''',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
