package com.newzkl.platform.plugin.blockchain.infrastructure.adapt.api;

import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitApi;
import com.newzkl.platform.plugin.blockchain.infrastructure.client.EvidenceClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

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
    public String submit(String evidenceNo, String contentHash, String meta) {
        return evidenceClient.submit(evidenceNo, contentHash, meta);
    }

    @Override
    public java.util.Optional<String> queryChainTxHash(String evidenceNo) {
        return evidenceClient.queryChainTxHash(evidenceNo);
    }
}
