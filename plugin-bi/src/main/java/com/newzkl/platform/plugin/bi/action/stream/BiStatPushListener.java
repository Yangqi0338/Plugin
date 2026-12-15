package com.newzkl.platform.plugin.bi.action.stream;

import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.plugin.bi.application.service.PlatformEvidenceService;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.model.constant.BiStatConstant;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RTopic;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * BI 统计推送触发监听
 *
 * <p>订阅 {@link BiStatConstant#STAT_PUSH_TOPIC}: 管理后台触发推送后, 各实例清缓存重聚合一帧,
 * 推给本实例全部 SSE 连接; 附带 SSE 心跳防代理断流</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BiStatPushListener {
    private final RedissonClient redissonClient;
    private final PlatformEvidenceService platformEvidenceService;
    private final BiStatSseRegistry biStatSseRegistry;

    private ScheduledExecutorService heartbeatExecutor;
    private int listenerId;

    /**
     * 订阅推送触发主题并启动心跳
     */
    @PostConstruct
    public void start() {
        RTopic topic = redissonClient.getTopic(BiStatConstant.STAT_PUSH_TOPIC);
        listenerId = topic.addListener(Boolean.class, (channel, message) -> push());
        heartbeatExecutor = Executors.newSingleThreadScheduledExecutor(
                Thread.ofVirtual().name("bi-stat-sse-heartbeat").factory());
        heartbeatExecutor.scheduleAtFixedRate(this::heartbeat, BiStatConstant.SSE_HEARTBEAT_SECONDS,
                BiStatConstant.SSE_HEARTBEAT_SECONDS, TimeUnit.SECONDS);
    }

    /**
     * 退订主题并停止心跳
     */
    @PreDestroy
    public void stop() {
        redissonClient.getTopic(BiStatConstant.STAT_PUSH_TOPIC).removeListener(listenerId);
        if (heartbeatExecutor != null) {
            heartbeatExecutor.shutdownNow();
        }
    }

    /**
     * 推送最新帧: 清缓存 → 重聚合 → 全连接推帧; 无连接时跳过聚合
     */
    void push() {
        if (biStatSseRegistry.size() == 0) {
            return;
        }
        try {
            BiCache.evict(RedisEnum.Key.BI_PLATFORM_HOME_PAGE.getCode(),
                    RedisEnum.Key.BI_PLATFORM_EVIDENCE.getCode());
            biStatSseRegistry.broadcast(platformEvidenceService.homePage());
        } catch (RuntimeException e) {
            log.warn("BI 统计推送帧失败", e);
        }
    }

    private void heartbeat() {
        try {
            biStatSseRegistry.heartbeat();
        } catch (RuntimeException e) {
            log.warn("BI 统计 SSE 心跳异常", e);
        }
    }
}
