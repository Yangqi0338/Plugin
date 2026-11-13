package com.newzkl.platform.plugin.blockchain.infrastructure.adapt.api;

import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitResult;
import com.newzkl.platform.plugin.blockchain.infrastructure.client.EvidenceClient;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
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
    @DisplayName("submit: 透传 bizType+evidenceNo+摘要+meta 至存证介质并返回提交结果")
    void submit_delegatesToClient() {
        when(evidenceClient.submit(BizType.ORDER_PAY, "CKC-20261006-1a2b3c", "hash-abc", "meta"))
                .thenReturn(EvidenceSubmitResult.of("tx-xyz", 2135353L));

        EvidenceSubmitResult result = evidenceSubmitApi.submit(BizType.ORDER_PAY, "CKC-20261006-1a2b3c", "hash-abc", "meta");

        assertEquals("tx-xyz", result.getChainTxHash());
        assertEquals(2135353L, result.getBlockHeight());
        verify(evidenceClient).submit(BizType.ORDER_PAY, "CKC-20261006-1a2b3c", "hash-abc", "meta");
    }

    @Test
    @DisplayName("queryChainTxHash: 透传预查至存证介质")
    void queryChainTxHash_delegatesToClient() {
        when(evidenceClient.queryChainTxHash(BizType.ORDER_PAY, "CKC-20261006-1a2b3c"))
                .thenReturn(Optional.of("tx-xyz"));

        assertEquals(Optional.of("tx-xyz"),
                evidenceSubmitApi.queryChainTxHash(BizType.ORDER_PAY, "CKC-20261006-1a2b3c"));
    }
}
