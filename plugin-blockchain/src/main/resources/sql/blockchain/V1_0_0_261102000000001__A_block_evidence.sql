-- 存证记录按归属角色各一条: 幂等键由 bizType+bizNo 扩为 bizType+bizNo+account_type 三元组
ALTER TABLE `block_evidence` DROP INDEX `uk_block_evidence_biz`,
  ADD UNIQUE INDEX `uk_block_evidence_biz`(`biz_type`, `biz_no`, `account_type`) COMMENT '同业务单据同归属角色只存一条, 并发落库撞索引按已存在处理';
