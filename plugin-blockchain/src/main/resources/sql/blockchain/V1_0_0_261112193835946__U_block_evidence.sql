-- 老数据迁移: State 码值按生命周期重排, 现网 2(已上链)/3(上链中) 对调
-- 单条 UPDATE CASE, 逐行按旧值算新值, 天然原子; 禁止拆两条顺序 UPDATE
UPDATE `block_evidence`
SET `evidence_state` = CASE WHEN `evidence_state` = 2 THEN 3 ELSE 2 END
WHERE `evidence_state` IN (2, 3);
