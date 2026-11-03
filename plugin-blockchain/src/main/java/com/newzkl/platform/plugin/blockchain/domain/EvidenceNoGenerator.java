package com.newzkl.platform.plugin.blockchain.domain;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import org.redisson.api.RAtomicLong;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;

/**
 * 存证编号生成器 {@code {clientId大写}-{yyyyMMdd}-{当日序号6位补零}}
 */
@Component
public class EvidenceNoGenerator {

    /**
     * 存证编号当日序号 Redis 键前缀 (键尾拼 {clientId}:{yyyyMMdd})
     */
    private static final String SEQ_KEY_PREFIX = "blockchain:evidence:no:seq:";

    private final RedissonClient redissonClient;

    public EvidenceNoGenerator(RedissonClient redissonClient) {
        this.redissonClient = redissonClient;
    }

    /**
     * 生成存证编号
     *
     * @param clientId 存证介质客户端标识 (前缀取其大写, 如 ckc → CKC)
     * @return 存证编号
     */
    public String generate(String clientId) {
        String date = DateUtil.format(LocalDateTime.now(), "yyyyMMdd");
        RAtomicLong seqCounter = redissonClient.getAtomicLong(SEQ_KEY_PREFIX + clientId + ":" + date);
        long seq = seqCounter.incrementAndGet();
        // 键只在无过期时补设 TTL, 跨天自然换键。不用 Redisson expireIfNotSet: 其实现是
        // INCR 后键必已存在, remainTimeToLive<0 即无 TTL, 并发下重复设同值过期无害
        if (seqCounter.remainTimeToLive() < 0) {
            seqCounter.expire(Duration.ofDays(2));
        }
        return format(clientId, date, seq);
    }

    /**
     * 拼装存证编号 (日期段与序号 key 的同源约束由 generate 保证)
     *
     * @param clientId 存证介质客户端标识
     * @param date     日期段 yyyyMMdd
     * @param seq      当日序号, 从 1 起
     * @return 存证编号
     */
    static String format(String clientId, String date, long seq) {
        return StrUtil.format("{}-{}-{}", clientId.toUpperCase(Locale.ROOT), date,
                String.format("%06d", seq));
    }
}
