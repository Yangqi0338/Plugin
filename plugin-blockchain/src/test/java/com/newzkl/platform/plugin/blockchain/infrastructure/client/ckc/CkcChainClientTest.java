package com.newzkl.platform.plugin.blockchain.infrastructure.client.ckc;

import com.newzkl.platform.plugin.blockchain.infrastructure.client.EvidenceClient;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code CkcChainClient} 行为测试
 *
 * <p>纯 JUnit 5 + Mockito, mock Forest 接口, 不发真实 HTTP</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CKC 链客户端: 按业务类型路由接口, create 成功取 chain_id, 失败抛异常进重试")
class CkcChainClientTest {

    @Mock
    private CkcChainApi ckcChainApi;

    @Captor
    private ArgumentCaptor<Map<String, String>> bizCaptor;

    @InjectMocks
    private CkcChainClient client;

    @Test
    @DisplayName("clientId 为 ckc")
    void clientId_isCkc() {
        assertEquals("ckc", client.clientId());
    }

    @Test
    @DisplayName("非证书类走 order_hash/create, code=200 返回链上记录编号")
    void submit_orderHash_success_returnsChainId() {
        CKCChainData data = new CKCChainData();
        data.setChainId("chain-xyz");
        CKCResponse<CKCChainData> resp = new CKCResponse<>();
        resp.setCode(200);
        resp.setData(data);
        when(ckcChainApi.createOrderHash(anyMap())).thenReturn(resp);

        String chainTxHash = client.submit(EvidenceBizType.ORDER_PAY, "9527", "hash-abc", "{\"tag\":\"t\",\"bizType\":\"B\"}");

        assertEquals("chain-xyz", chainTxHash);
        verify(ckcChainApi).createOrderHash(bizCaptor.capture());
        Map<String, String> biz = bizCaptor.getValue();
        assertEquals("9527", biz.get("order_no"));
        assertEquals("hash-abc", biz.get("hash"));
        assertEquals("{\"tag\":\"t\",\"bizType\":\"B\"}", biz.get("meta"));
    }

    @Test
    @DisplayName("证书类路由 cert/create, 不走 order_hash/create")
    void submit_certificate_routesToCreateCert() {
        CKCResponse<CKCChainData> resp = new CKCResponse<>();
        resp.setCode(200);
        when(ckcChainApi.createCert(anyMap())).thenReturn(resp);

        client.submit(EvidenceBizType.CERTIFICATE_ISSUE, "CKC-20261006-1a2b3c", "hash-abc", null);

        verify(ckcChainApi).createCert(bizCaptor.capture());
        verify(ckcChainApi, never()).createOrderHash(anyMap());
        Map<String, String> biz = bizCaptor.getValue();
        assertEquals("CKC-20261006-1a2b3c", biz.get("cert_id"));
        assertEquals("证书签发", biz.get("title"));
        assertEquals("hash-abc", biz.get("hash"));
    }

    @Test
    @DisplayName("code!=200 抛异常, 由 Job markFail 重试链路兜底")
    void submit_failCode_throws() {
        CKCResponse<CKCChainData> resp = new CKCResponse<>();
        resp.setCode(500);
        resp.setMsg("签名错误");
        when(ckcChainApi.createOrderHash(anyMap())).thenReturn(resp);

        assertThrows(IllegalStateException.class, () -> client.submit(EvidenceBizType.ORDER_PAY, "9527", "hash-abc", null));
    }

    @Test
    @DisplayName("响应为 null 抛异常")
    void submit_nullResponse_throws() {
        when(ckcChainApi.createOrderHash(anyMap())).thenReturn(null);

        assertThrows(IllegalStateException.class, () -> client.submit(EvidenceBizType.ORDER_PAY, "9527", "hash-abc", null));
    }

    @Test
    @DisplayName("meta 为空不进业务参数")
    void submit_nullMeta_skipsMetaField() {
        CKCResponse<CKCChainData> resp = new CKCResponse<>();
        resp.setCode(200);
        when(ckcChainApi.createOrderHash(anyMap())).thenReturn(resp);

        assertNull(client.submit(EvidenceBizType.ORDER_PAY, "9527", "hash-abc", null));

        verify(ckcChainApi).createOrderHash(bizCaptor.capture());
        assertNull(bizCaptor.getValue().get("meta"));
    }

    @Test
    @DisplayName("预查: 非证书类走 order_hash/query, 命中返回 chain_id")
    void queryChainTxHash_orderHash_found() {
        CKCChainData data = new CKCChainData();
        data.setChainId("chain-xyz");
        CKCResponse<CKCChainData> resp = new CKCResponse<>();
        resp.setCode(200);
        resp.setData(data);
        when(ckcChainApi.queryOrderHash(anyMap())).thenReturn(resp);

        Optional<String> chainTxHash = client.queryChainTxHash(EvidenceBizType.ORDER_PAY, "CKC-20261006-1a2b3c");

        assertTrue(chainTxHash.isPresent());
        assertEquals("chain-xyz", chainTxHash.get());
        verify(ckcChainApi).queryOrderHash(bizCaptor.capture());
        assertEquals("CKC-20261006-1a2b3c", bizCaptor.getValue().get("order_no"));
    }

    @Test
    @DisplayName("预查: 证书类走 cert/query, 以 evidenceNo 作 cert_id")
    void queryChainTxHash_certificate_routesToQueryCert() {
        CKCResponse<CKCChainData> resp = new CKCResponse<>();
        resp.setCode(200);
        when(ckcChainApi.queryCert(anyMap())).thenReturn(resp);

        Optional<String> chainTxHash = client.queryChainTxHash(EvidenceBizType.CERTIFICATE_ISSUE, "CKC-20261006-1a2b3c");

        assertTrue(chainTxHash.isEmpty());
        verify(ckcChainApi).queryCert(bizCaptor.capture());
        verify(ckcChainApi, never()).queryOrderHash(anyMap());
        assertEquals("CKC-20261006-1a2b3c", bizCaptor.getValue().get("cert_id"));
    }

    @Test
    @DisplayName("预查: 非 200 视为链上不存在返回 empty, 不阻断提交路径")
    void queryChainTxHash_failCode_returnsEmpty() {
        CKCResponse<CKCChainData> resp = new CKCResponse<>();
        resp.setCode(500);
        resp.setMsg("记录不存在");
        when(ckcChainApi.queryOrderHash(anyMap())).thenReturn(resp);

        assertTrue(client.queryChainTxHash(EvidenceBizType.ORDER_PAY, "CKC-20261006-1a2b3c").isEmpty());
    }

    @Test
    @DisplayName("预查: 响应为 null 视为链上不存在返回 empty")
    void queryChainTxHash_nullResponse_returnsEmpty() {
        when(ckcChainApi.queryOrderHash(anyMap())).thenReturn(null);

        assertTrue(client.queryChainTxHash(EvidenceBizType.ORDER_PAY, "CKC-20261006-1a2b3c").isEmpty());
    }

    @Test
    @DisplayName("实现 EvidenceClient SPI")
    void implementsEvidenceClientSpi() {
        EvidenceClient spi = client;
        assertEquals("ckc", spi.clientId());
    }
}
