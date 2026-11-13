package com.newzkl.platform.plugin.blockchain.infrastructure.client;

import cn.hutool.crypto.SecureUtil;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitResult;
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
@ConditionalOnProperty(prefix = "blockchain.evidence.chain", name = "provider", havingValue = "mysql", matchIfMissing = true)
public class MysqlEvidenceClient implements EvidenceClient {

    /**
     * 客户端标识
     */
    private static final String CLIENT_ID = "mysql";

    @Override
    public String clientId() {
        return CLIENT_ID;
    }

    /**
     * 伪存证不出链, 无链名称
     */
    @Override
    public String chainName() {
        return "mysql";
    }

    /**
     * 伪存证提交: 不出链, 返回按存证编号确定性派生的伪造交易 hash (同一编号恒同值, 幂等与核验比对自洽), 无区块高度
     */
    @Override
    public EvidenceSubmitResult submit(BizType bizType, String evidenceNo, String contentHash, String meta) {
        return EvidenceSubmitResult.of(mockChainTxHash(evidenceNo), null);
    }

    /**
     * 伪存证回查: 与提交同一派生源, 核验比对恒一致
     */
    @Override
    public Optional<String> queryChainTxHash(BizType bizType, String evidenceNo) {
        return Optional.of(mockChainTxHash(evidenceNo));
    }

    private String mockChainTxHash(String evidenceNo) {
        return clientId() + "-" + SecureUtil.sha256(evidenceNo);
    }
}
