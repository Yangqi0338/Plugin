package com.newzkl.platform.plugin.bi.action.stream;

import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.service.StoreDisplayDomain;
import com.newzkl.platform.plugin.bi.domain.service.StoreStatDomain;
import com.newzkl.platform.plugin.bi.model.constant.BiStatConstant;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDataflowRes;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RTopic;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 门店经营数据推送触发监听
 *
 * <p>订阅 {@link BiStatConstant#STORE_STAT_PUSH_TOPIC}: 门店累加任务抽中 dataflow 类指标后,
 * 各实例对本实例有 SSE 连接的门店逐店清缓存重聚合(真实+演示)推帧; 附带 SSE 心跳防代理断流</p>
 *
 * @author noah
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StoreStatPushListener {

    private final RedissonClient redissonClient;
    private final StoreStatSseRegistry storeStatSseRegistry;
    private final StoreDisplayDomain storeDisplayDomain;
    private final StoreStatDomain storeStatDomain;

    private ScheduledExecutorService heartbeatExecutor;
    private int listenerId;

    /**
     * 订阅推送触发主题并启动心跳
     */
    @PostConstruct
    public void start() {
        RTopic topic = redissonClient.getTopic(BiStatConstant.STORE_STAT_PUSH_TOPIC);
        listenerId = topic.addListener(Boolean.class, (channel, message) -> push());
        heartbeatExecutor = Executors.newSingleThreadScheduledExecutor(
                Thread.ofVirtual().name("bi-store-stat-sse-heartbeat").factory());
        heartbeatExecutor.scheduleAtFixedRate(this::heartbeat, BiStatConstant.SSE_HEARTBEAT_SECONDS,
                BiStatConstant.SSE_HEARTBEAT_SECONDS, TimeUnit.SECONDS);
    }

    /**
     * 退订主题并停止心跳
     */
    @PreDestroy
    public void stop() {
        redissonClient.getTopic(BiStatConstant.STORE_STAT_PUSH_TOPIC).removeListener(listenerId);
        if (heartbeatExecutor != null) {
            heartbeatExecutor.shutdownNow();
        }
    }

    /**
     * 推送最新帧: 逐店(选中判定 → 清缓存 → 重聚合叠演示 → 该店全连接推帧)
     *
     * <p>无连接的实例整体跳过; 未选中门店跳过不聚合不推(demo 累加不改变其纯真实静态展示值,
     * 推帧为无效流量); 单店失败不影响其他店</p>
     */
    void push() {
        Map<Long, Set<Long>> accountsByStore = storeStatSseRegistry.connectedAccountsByStore();
        for (Map.Entry<Long, Set<Long>> entry : accountsByStore.entrySet()) {
            Long storeId = entry.getKey();
            try {
                if (!storeDisplayDomain.isSelectedStore(storeId)) {
                    continue;
                }
                Set<Long> accountIds = entry.getValue();
                BiCache.evict(accountIds.stream()
                        .map(id -> RedisEnum.Key.BI_STORE_DATAFLOW.getCode(id, storeId))
                        .toArray(String[]::new));
                // 重聚合直接走领域出站口不经缓存; 上链 2 项按连接账号隔离, 同店多账号任取其一:
                // 连接注册前已经 /bi/store/stream 的门店归属 fail-closed 校验(StoreService#resolveStore),
                // 同店连接账号必然同渠道, 任取其一聚合即为该店口径
                Long accountId = accountIds.iterator().next();
                StoreDataflowRes frame = storeDisplayDomain.overlayDataflow(
                        storeStatDomain.dataflow(accountId, storeId));
                if (frame != null) {
                    storeStatSseRegistry.broadcast(storeId, frame);
                }
            } catch (RuntimeException e) {
                log.warn("门店经营数据推送帧失败, storeId={}", storeId, e);
            }
        }
    }

    private void heartbeat() {
        try {
            storeStatSseRegistry.heartbeat();
        } catch (RuntimeException e) {
            log.warn("门店经营数据 SSE 心跳异常", e);
        }
    }
}
