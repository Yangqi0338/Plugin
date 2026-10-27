ALTER TABLE
  `block_evidence` ADD COLUMN `fee_cent` bigint NULL COMMENT '上链费用(分, 扣费段落库; NULL=免费上链, 终态退款金额以此为准)' AFTER `evidence_state`;

-- 枚举码调整: 原 FAIL=3 挪为 4, 3 让位给新状态 CHAINING(上链中); 存量终态失败行迁移
UPDATE `block_evidence` SET `evidence_state` = 4 WHERE `evidence_state` = 3;
