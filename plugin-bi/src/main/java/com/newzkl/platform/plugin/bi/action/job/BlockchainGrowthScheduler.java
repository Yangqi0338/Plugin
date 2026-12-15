package com.newzkl.platform.plugin.bi.action.job;

import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.adapt.api.BiStatPushApi;
import com.newzkl.platform.plugin.bi.domain.service.HomePageStrategyDomain;
import com.newzkl.platform.plugin.bi.model.dto.HomePageBlockConfigDTO;
import com.newzkl.platform.plugin.bi.model.enums.HomePageTypeEnum;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 知链数据演示增长调度器
 *
 * <p>应用内自调度(与 SSE 心跳同风格): 每秒一次 tick, Redisson tryLock 非阻塞互斥,
 * 持锁实例按三块各自的触发间隔到点增长; 多块同 tick 到点合并为一次推送</p>
 */
@Slf4j
//@Component
@RequiredArgsConstructor
public class BlockchainGrowthScheduler {
    /**
     * 增长互斥锁 key
     *
     * @ext tryLock(waitTime=0) 非阻塞, 多实例只有持锁实例执行增长
     */
    private static final String LOCK_KEY = "bi:blockchain:growth:lock";
    /**
     * tick 状态 key
     *
     * @ext hash 字段 {block 小写}_last_fire(top/bottom/footer), 存上次触发 epoch millis, 跨重启不重复补触发
     */
    private static final String TICK_KEY = "bi:blockchain:tick";

    private final RedissonClient redissonClient;
    private final HomePageStrategyDomain homePageStrategyDomain;
    private final BiStatPushApi biStatPushApi;

    private ScheduledExecutorService executor;

    /**
     * 启动每秒 tick
     */
    @PostConstruct
    public void start() {
        executor = Executors.newSingleThreadScheduledExecutor(Thread.ofVirtual().name("bi-blockchain-growth").factory());
        executor.scheduleAtFixedRate(this::tick, 1, 1, TimeUnit.SECONDS);
        log.info("知链演示增长调度器已启动");
    }

    /**
     * 停止 tick
     */
    @PreDestroy
    public void stop() {
        if (executor != null) {
            executor.shutdownNow();
        }
    }

    /**
     * 单次 tick: 持锁检查各块到点情况, 任一块有变化统一推送一帧
     */
    void tick() {
        RLock lock = redissonClient.getLock(LOCK_KEY);
        boolean locked = false;
        try {
            // waitTime 0: 拿不到说明其他实例正在执行, 本轮跳过
            locked = lock.tryLock(0, 5, TimeUnit.SECONDS);
            if (!locked) {
                return;
            }
            boolean changed = false;
            for (HomePageTypeEnum.Block block : HomePageTypeEnum.blocks()) {
                changed |= growBlockIfDue(block);
            }
            if (changed) {
                BiCache.evict(RedisEnum.Key.BI_PLATFORM_HOME_PAGE.getCode(), RedisEnum.Key.BI_PLATFORM_EVIDENCE.getCode());
                biStatPushApi.publishPush();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException e) {
            log.warn("知链演示增长 tick 异常", e);
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * 单块到点增长
     *
     * @param block 块存储码
     * @return 该块是否有演示值变化
     */
    private boolean growBlockIfDue(HomePageTypeEnum.Block block) {
        HomePageBlockConfigDTO config = homePageStrategyDomain.listBlockConfigsWithDefault().stream()
                .filter(item -> block.getCode().equals(item.getBlock()))
                .findFirst().orElse(null);
        // 间隔未配置/非正 视为永不触发
        if (config == null || config.getIntervalSeconds() == null || config.getIntervalSeconds() <= 0) {
            return false;
        }
        String field = block.getCode().toLowerCase() + "_last_fire";
        long now = System.currentTimeMillis();
        Object lastFire = RedisUtil.hGet(TICK_KEY, field);
        if (lastFire != null && now - Long.parseLong(lastFire.toString()) < config.getIntervalSeconds() * 1000L) {
            return false;
        }
        // 先写回触发时间再增长: 宕机重启不补触发, 慢执行不重复入队
        RedisUtil.hSet(TICK_KEY, field, now);
        return homePageStrategyDomain.growBlock(block);
    }
}
