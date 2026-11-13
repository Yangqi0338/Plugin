package com.newzkl.platform.plugin.blockchain.infrastructure.adapt.api;

import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitResult;
import com.newzkl.platform.plugin.blockchain.infrastructure.client.EvidenceClient;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 存证提交出站端口实现
 *
 * <p>consumer 链路: domain 只见 {@link EvidenceSubmitApi} 端口, 本实现委托存证介质客户端,
 * 真链切换只换 {@code EvidenceClient} 实现类, domain 与本类零改动</p>
 *
 * @author noah
 */
@Component
@RequiredArgsConstructor
public class EvidenceSubmitApiImpl implements EvidenceSubmitApi {

    private final EvidenceClient evidenceClient;

    @Override
    public EvidenceSubmitResult submit(BizType bizType, String evidenceNo, String contentHash, String meta) {
        return evidenceClient.submit(bizType, evidenceNo, contentHash, meta);
    }

    @Override
    public Optional<String> queryChainTxHash(BizType bizType, String evidenceNo) {
        return evidenceClient.queryChainTxHash(bizType, evidenceNo);
    }

    @Override
    public String clientId() {
        return evidenceClient.clientId();
    }

    @Override
    public String chainName(String clientId) {
        // 历史记录可能由切换前的介质落库, 介质不符不冒名展示
        return clientId != null && clientId.equals(evidenceClient.clientId())
                ? evidenceClient.chainName() : null;
    }
}
