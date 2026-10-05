package com.newzkl.platform.plugin.blockchain.infrastructure.client.ckc;

import com.newzkl.platform.plugin.blockchain.infrastructure.client.EvidenceClient;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyMap;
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
@DisplayName("CKC 链客户端: create 成功取 chain_id, 失败抛异常进重试")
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
    @DisplayName("code=200 返回链上记录编号")
    void submit_success_returnsChainId() {
        CKCChainData data = new CKCChainData();
        data.setChainId("chain-xyz");
        CKCResponse<CKCChainData> resp = new CKCResponse<>();
        resp.setCode(200);
        resp.setData(data);
        when(ckcChainApi.createOrderHash(anyMap())).thenReturn(resp);

        String chainTxHash = client.submit("9527", "hash-abc", "{\"tag\":\"t\",\"bizType\":\"B\"}");

        assertEquals("chain-xyz", chainTxHash);
        verify(ckcChainApi).createOrderHash(bizCaptor.capture());
        Map<String, String> biz = bizCaptor.getValue();
        assertEquals("9527", biz.get("order_no"));
        assertEquals("hash-abc", biz.get("hash"));
        assertEquals("{\"tag\":\"t\",\"bizType\":\"B\"}", biz.get("meta"));
    }

    @Test
    @DisplayName("code!=200 抛异常, 由 Job markFail 重试链路兜底")
    void submit_failCode_throws() {
        CKCResponse<CKCChainData> resp = new CKCResponse<>();
        resp.setCode(500);
        resp.setMsg("签名错误");
        when(ckcChainApi.createOrderHash(anyMap())).thenReturn(resp);

        assertThrows(IllegalStateException.class, () -> client.submit("9527", "hash-abc", null));
    }

    @Test
    @DisplayName("响应为 null 抛异常")
    void submit_nullResponse_throws() {
        when(ckcChainApi.createOrderHash(anyMap())).thenReturn(null);

        assertThrows(IllegalStateException.class, () -> client.submit("9527", "hash-abc", null));
    }

    @Test
    @DisplayName("meta 为空不进业务参数")
    void submit_nullMeta_skipsMetaField() {
        CKCResponse<CKCChainData> resp = new CKCResponse<>();
        resp.setCode(200);
        when(ckcChainApi.createOrderHash(anyMap())).thenReturn(resp);

        assertNull(client.submit("9527", "hash-abc", null));

        verify(ckcChainApi).createOrderHash(bizCaptor.capture());
        assertNull(bizCaptor.getValue().get("meta"));
    }

    @Test
    @DisplayName("实现 EvidenceClient SPI")
    void implementsEvidenceClientSpi() {
        EvidenceClient spi = client;
        assertEquals("ckc", spi.clientId());
    }
}
