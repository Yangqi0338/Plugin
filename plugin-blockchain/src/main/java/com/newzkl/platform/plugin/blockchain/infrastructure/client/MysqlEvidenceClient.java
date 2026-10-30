package com.newzkl.platform.plugin.blockchain.infrastructure.client;

import cn.hutool.crypto.SecureUtil;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * MySQL 伪存证客户端 (MVP 默认)
 *
 * <p>不实际上链, 提交即成功并返回按存证编号确定性生成的伪造交易 hash,
 * CKC 接入前联调主流程用(上链/核验/展示全链路可走通)。
 * 配置 {@code blockchain.evidence.chain.provider=ckc} 时由 {@code CkcChainClient} 接管</p>
 *
 * @author noah
 */
@Component
@ConditionalOnProperty(prefix = "blockchain.evidence.chain", name = "provider",
        havingValue = "mysql", matchIfMissing = true)
public class MysqlEvidenceClient implements EvidenceClient {

    /**
     * 客户端标识
     */
    private static final String CLIENT_ID = "mysql";

    /**
     * 伪造交易 hash 前缀 (联调数据标识, 便于与真链数据区分)
     */
    private static final String MOCK_HASH_PREFIX = "MOCK-";

    @Override
    public String clientId() {
        return CLIENT_ID;
    }

    /**
     * 伪存证提交: 不出链, 返回伪造交易 hash
     *
     * <p>hash 按存证编号确定性派生: 同一编号重复提交/预查/核验回查恒得同一值,
     * 幂等与核验比对全链路自洽; bizType/contentHash/meta 不参与派生</p>
     */
    @Override
    public String submit(BizType bizType, String evidenceNo, String contentHash, String meta) {
        return mockChainTxHash(evidenceNo);
    }

    /**
     * 伪存证回查: 与提交同一派生源, 核验比对恒一致
     */
    @Override
    public Optional<String> queryChainTxHash(BizType bizType, String evidenceNo) {
        return Optional.of(mockChainTxHash(evidenceNo));
    }

    /**
     * 按存证编号派生伪造交易 hash
     *
     * @param evidenceNo 存证编号
     * @return 伪造交易 hash (MOCK- 前缀 + SHA-256 十六进制)
     */
    private String mockChainTxHash(String evidenceNo) {
        return MOCK_HASH_PREFIX + SecureUtil.sha256(evidenceNo);
    }
}
