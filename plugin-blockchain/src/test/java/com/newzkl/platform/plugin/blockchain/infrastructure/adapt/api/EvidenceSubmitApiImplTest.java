package com.newzkl.platform.plugin.blockchain.infrastructure.adapt.api;

import com.newzkl.platform.plugin.blockchain.infrastructure.client.EvidenceClient;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code EvidenceSubmitApiImpl} 行为测试
 *
 * <p>纯 JUnit 5 + Mockito, 验证出站端口对存证介质的透传委托</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("存证提交端口实现: 委托 EvidenceClient")
class EvidenceSubmitApiImplTest {

    @Mock
    private EvidenceClient evidenceClient;

    @InjectMocks
    private EvidenceSubmitApiImpl evidenceSubmitApi;

    @Test
    @DisplayName("submit: 透传 bizType+evidenceNo+摘要+meta 至存证介质并返回链上 hash")
    void submit_delegatesToClient() {
        when(evidenceClient.submit(EvidenceBizType.ORDER_PAY, "CKC-20261006-1a2b3c", "hash-abc", "meta"))
                .thenReturn("tx-xyz");

        String chainTxHash = evidenceSubmitApi.submit(EvidenceBizType.ORDER_PAY, "CKC-20261006-1a2b3c", "hash-abc", "meta");

        assertEquals("tx-xyz", chainTxHash);
        verify(evidenceClient).submit(EvidenceBizType.ORDER_PAY, "CKC-20261006-1a2b3c", "hash-abc", "meta");
    }

    @Test
    @DisplayName("queryChainTxHash: 透传预查至存证介质")
    void queryChainTxHash_delegatesToClient() {
        when(evidenceClient.queryChainTxHash(EvidenceBizType.ORDER_PAY, "CKC-20261006-1a2b3c"))
                .thenReturn(Optional.of("tx-xyz"));

        assertEquals(Optional.of("tx-xyz"),
                evidenceSubmitApi.queryChainTxHash(EvidenceBizType.ORDER_PAY, "CKC-20261006-1a2b3c"));
    }
}
