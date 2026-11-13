-- block_evidence 加列: 业务发生时间 / 区块高度
-- 同步更新 evidence_state 列注释 (State 码值按生命周期重排: 2↔3 对调, 见 planning/09)
ALTER TABLE `block_evidence`
    MODIFY COLUMN `evidence_state` tinyint NOT NULL DEFAULT 1 COMMENT '存证状态码 (1 待上链/2 上链中/3 已上链/4 存证失败/5 已核验)',
    ADD COLUMN `biz_time` datetime NULL DEFAULT NULL COMMENT '业务发生时间 (业务单据发生时点, 存证写入时落值)' AFTER `evidence_state`,
    ADD COLUMN `block_height` bigint NULL DEFAULT NULL COMMENT '区块高度 (上链成功链上返回, 伪存证为 null)' AFTER `chain_tx_hash`;
