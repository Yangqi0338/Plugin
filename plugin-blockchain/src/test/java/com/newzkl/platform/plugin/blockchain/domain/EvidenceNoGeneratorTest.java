package com.newzkl.platform.plugin.blockchain.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.redisson.api.RAtomicLong;
import org.redisson.api.RedissonClient;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code EvidenceNoGenerator} 测试: Redis 当日序号 + 格式拼装
 */
@DisplayName("存证编号: 前缀大写 + 日期段 + 当日序号 6 位补零")
class EvidenceNoGeneratorTest {

    @Test
    @DisplayName("generate: Redis 当日序号自增后进格式拼装, 键按 client 按天隔离")
    void generate_incrDailySeqFromRedis() {
        RedissonClient redissonClient = mock(RedissonClient.class);
        RAtomicLong seqCounter = mock(RAtomicLong.class);
        when(redissonClient.getAtomicLong(anyString())).thenReturn(seqCounter);
        when(seqCounter.incrementAndGet()).thenReturn(2153L);
        // 键已有 TTL: 不再补设过期
        when(seqCounter.remainTimeToLive()).thenReturn(172_800_000L);
        EvidenceNoGenerator generator = new EvidenceNoGenerator(redissonClient);

        String evidenceNo = generator.generate("ckc");

        assertTrue(evidenceNo.matches("CKC-\\d{8}-002153"), "编号格式应为 CKC-{yyyyMMdd}-002153 : " + evidenceNo);
        verify(redissonClient).getAtomicLong(anyString());
        verify(seqCounter, never()).expire(any(Duration.class));
    }

    @Test
    @DisplayName("generate: 键无 TTL 时补设 2 天过期 (兼容 Redis<7, 不用 PEXPIRE NX)")
    void generate_setsTtlWhenAbsent() {
        RedissonClient redissonClient = mock(RedissonClient.class);
        RAtomicLong seqCounter = mock(RAtomicLong.class);
        when(redissonClient.getAtomicLong(anyString())).thenReturn(seqCounter);
        when(seqCounter.incrementAndGet()).thenReturn(1L);
        when(seqCounter.remainTimeToLive()).thenReturn(-1L);
        EvidenceNoGenerator generator = new EvidenceNoGenerator(redissonClient);

        generator.generate("ckc");

        verify(seqCounter).expire(Duration.ofDays(2));
    }

    @Test
    @DisplayName("format: 常规序号补零到 6 位")
    void format_padsSeqToSixDigits() {
        String evidenceNo = EvidenceNoGenerator.format("ckc", "20260807", 2153L);
        assertEquals("CKC-20260807-002153", evidenceNo);
    }

    @Test
    @DisplayName("format: 序号超 999999 自然进位, 唯一性不丢")
    void format_seqOverflowCarriesNaturally() {
        String evidenceNo = EvidenceNoGenerator.format("CKC", "20260807", 1234567L);
        assertEquals("CKC-20260807-1234567", evidenceNo);
    }
}
