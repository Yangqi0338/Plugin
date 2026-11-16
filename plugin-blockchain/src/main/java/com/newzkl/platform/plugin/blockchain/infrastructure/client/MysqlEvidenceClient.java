package com.newzkl.platform.plugin.blockchain.infrastructure.client;

import cn.hutool.crypto.SecureUtil;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitResult;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import lombok.RequiredArgsConstructor;
import org.redisson.api.RAtomicLong;
import org.redisson.api.RedissonClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * MySQL 伪存证客户端
 *
 * @author noah
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "blockchain.evidence.chain", name = "provider", havingValue = "mysql", matchIfMissing = true)
public class MysqlEvidenceClient implements EvidenceClient {

    /**
     * 客户端标识 (仿真 CKC, 与真链客户端同值, 切链后历史联调数据追溯不断)
     */
    private static final String CLIENT_ID = "ckc";

    /**
     * 伪区块高度 Redis 累加键 (模拟出块计数)
     */
    private static final String MOCK_BLOCK_HEIGHT_KEY = "blockchain:evidence:mock:block:height";

    /**
     * 伪已提交存证编号 Redis 集合键 (模拟链上已有存证, 预查命中判定源)
     */
    private static final String MOCK_SUBMITTED_KEY = "blockchain:evidence:mock:submitted";

    /**
     * 伪区块高度起始值 (量级仿真真链主网当前高度)
     */
    private static final long MOCK_BLOCK_HEIGHT_INIT = 2_000_000L;

    private final RedissonClient redissonClient;

    @Override
    public String clientId() {
        return CLIENT_ID;
    }

    /**
     * 链展示名 (仿真 CKC, 与真链客户端同值)
     */
    @Override
    public String chainName() {
        return "中国知链CKC主网";
    }

    /**
     * 伪存证提交: 不出链, 登记存证编号至已提交集合, 返回按编号确定性派生的伪造交易 hash 与 Redis 累加模拟的伪区块高度
     * (交易 hash 同一编号恒同值, 幂等与核验比对自洽; 高度模拟出块递增)
     */
    @Override
    public EvidenceSubmitResult submit(BizType bizType, String evidenceNo, String contentHash, String meta) {
        redissonClient.getSet(MOCK_SUBMITTED_KEY).add(evidenceNo);
        return EvidenceSubmitResult.of(mockChainTxHash(evidenceNo), mockBlockHeight());
    }

    /**
     * 伪存证回查: 仅提交过的存证返回确定性 hash (与提交同一派生源, 核验比对恒一致), 未提交返回 empty 模拟链上不存在,
     * 保证提交路径的预查放行到 submit 产生区块高度
     */
    @Override
    public Optional<String> queryChainTxHash(BizType bizType, String evidenceNo) {
        if (!redissonClient.getSet(MOCK_SUBMITTED_KEY).contains(evidenceNo)) {
            return Optional.empty();
        }
        return Optional.of(mockChainTxHash(evidenceNo));
    }

    /**
     * 伪交易 hash: 0x 前缀 + 按存证编号确定性派生的 64 位十六进制 (格式仿真真链, 同一编号恒同值)
     */
    private String mockChainTxHash(String evidenceNo) {
        return "0x" + SecureUtil.sha256(evidenceNo);
    }

    /**
     * 伪区块高度: Redis 累加缓存值模拟出块递增, 首次使用从起始高度起跳
     */
    private Long mockBlockHeight() {
        RAtomicLong heightCounter = redissonClient.getAtomicLong(MOCK_BLOCK_HEIGHT_KEY);
        // 首次使用(或 Redis 清空后)初始化为起始高度, CAS 并发下仅一次生效
        heightCounter.compareAndSet(0, MOCK_BLOCK_HEIGHT_INIT);
        return heightCounter.incrementAndGet();
    }
}
