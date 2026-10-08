package com.newzkl.platform.plugin.blockchain.infrastructure.client;

import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * MySQL 伪存证客户端 (MVP 默认)
 *
 * <p>不实际上链, hash + 编号落库即视为存证成功。用于演示/招商快速可用。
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

    @Override
    public String clientId() {
        return CLIENT_ID;
    }

    /**
     * 伪存证: 无链上提交, 链上交易 hash 为 null; bizType/evidenceNo/meta 仅真链实现使用
     */
    @Override
    public String submit(EvidenceBizType bizType, String evidenceNo, String contentHash, String meta) {
        return null;
    }
}
