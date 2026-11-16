package com.newzkl.platform.plugin.blockchain.infrastructure.client;

import cn.hutool.crypto.SecureUtil;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitResult;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.redisson.api.RAtomicLong;
import org.redisson.api.RSet;
import org.redisson.api.RedissonClient;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code MysqlEvidenceClient} 行为测试: 预查按提交记录命中, 提交产出伪 hash 与伪高度
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("伪存证客户端: 未提交预查 empty 放行 submit, 提交后预查命中且高度递增")
class MysqlEvidenceClientTest {

    private static final String EVIDENCE_NO = "CKC-20260807-000001";

    @Mock
    private RedissonClient redissonClient;

    @Mock
    private RAtomicLong heightCounter;

    @Mock
    private RSet<String> submittedSet;

    private MysqlEvidenceClient client;

    @BeforeEach
    void setUp() {
        lenient().doReturn(submittedSet).when(redissonClient).getSet(anyString());
        client = new MysqlEvidenceClient(redissonClient);
    }

    @Test
    @DisplayName("未提交: 预查返回 empty, 保证提交路径放行到 submit 产生区块高度")
    void query_notSubmitted_returnsEmpty() {
        when(submittedSet.contains(EVIDENCE_NO)).thenReturn(false);

        assertTrue(client.queryChainTxHash(BizType.ORDER_PAY, EVIDENCE_NO).isEmpty());
    }

    @Test
    @DisplayName("提交: 登记存证编号, 返回确定性 hash 与 Redis 累加伪高度")
    void submit_registersAndReturnsHeight() {
        when(redissonClient.getAtomicLong(anyString())).thenReturn(heightCounter);
        when(heightCounter.compareAndSet(0, 2_000_000L)).thenReturn(true);
        when(heightCounter.incrementAndGet()).thenReturn(2_000_001L);

        EvidenceSubmitResult result = client.submit(BizType.ORDER_PAY, EVIDENCE_NO, "hash-x", "{}");

        verify(submittedSet).add(EVIDENCE_NO);
        assertEquals("0x" + SecureUtil.sha256(EVIDENCE_NO), result.getChainTxHash());
        assertEquals(2_000_001L, result.getBlockHeight());
    }

    @Test
    @DisplayName("已提交: 预查返回与提交同源的确定性 hash, 核验比对自洽")
    void query_submitted_returnsDeterministicHash() {
        when(submittedSet.contains(EVIDENCE_NO)).thenReturn(true);

        Optional<String> chainTxHash = client.queryChainTxHash(BizType.ORDER_PAY, EVIDENCE_NO);

        assertTrue(chainTxHash.isPresent());
        assertEquals("0x" + SecureUtil.sha256(EVIDENCE_NO), chainTxHash.get());
    }

    @Test
    @DisplayName("clientId/chainName: 仿真 CKC 与真链客户端同值")
    void clientIdAndChainName_simulateCkc() {
        assertEquals("ckc", client.clientId());
        assertEquals("中国知链CKC主网", client.chainName());
    }
}
