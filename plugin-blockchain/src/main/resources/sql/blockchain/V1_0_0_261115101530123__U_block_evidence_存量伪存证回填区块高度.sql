-- 存量伪存证回填: 伪存证客户端历史缺陷 (预查无条件命中导致 submit 路径未走), 已上链记录区块高度未落库
-- 高度取 起始高度 2000000 + id, 与伪存证 Redis 计数键 (blockchain:evidence:mock:block:height) 量级一致
UPDATE `block_evidence`
SET `block_height` = 2000000 + `id`
WHERE `block_height` IS NULL
  AND `chain_tx_hash` IS NOT NULL
  AND `evidence_state` IN (3, 5);
