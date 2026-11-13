-- block_evidence 扣费口径由「按上链价格扣钱」切换为「扣上链次数」, 每条存证固定扣 1 次:
-- 扣减量恒定无需快照, fee_cent 字段整体删除; 「是否扣过」由平台配置场景开关实时判定, 不落库
-- 存量行为旧计费口径扣的金额(分), 随列删除一并作废; 在途 CHAINING 行已扣款项人工对账
ALTER TABLE `block_evidence` DROP COLUMN `fee_cent`;
