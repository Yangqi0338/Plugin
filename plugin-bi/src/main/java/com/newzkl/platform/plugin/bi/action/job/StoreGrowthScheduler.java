package com.newzkl.platform.plugin.bi.action.job;

import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.plugin.bi.domain.adapt.api.StoreStatPushApi;
import com.newzkl.platform.plugin.bi.domain.service.StoreDisplayDomain;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayPaceDTO;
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
 * 门店演示数据累加调度器
 *
 * <p>应用内自调度(非 XXL-JOB): 每秒一次 tick, Redisson tryLock 非阻塞互斥, 持锁实例按
 * 累加节奏配置到点执行 {@link StoreDisplayDomain#growTick()}; 抽中 dataflow 类指标仅发布
 * 推送触发信号, BI_STORE_DATAFLOW 缓存清理由推送监听侧按本实例连接门店执行, 此处不重复驱逐</p>
 *
 * <p>与 {@link BlockchainGrowthScheduler} 的差异: 本类 @Component 生效(先例被注释是历史遗留);
 * 先例按三块各自间隔逐块增长并合并推送, 本类按单行节奏配置整体累加, 推送与否由 growTick
 * 是否抽中 dataflow 类指标决定, 未抽中静默</p>
 *
 * <p>demo 累加为读改写非原子, 依赖本锁单实例执行保证不并发累加</p>
 *
 * @author noah
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StoreGrowthScheduler {
    /**
     * 累加互斥锁 key
     *
     * @ext tryLock(waitTime=0) 非阻塞, 多实例只有持锁实例执行累加
     */
    private static final String LOCK_KEY = "bi:store:display:growth:lock";
    /**
     * tick 状态 key
     *
     * @ext hash 字段 last_fire 存上次触发 epoch millis, 单行节奏配置仅一个字段, 跨重启不重复补触发
     */
    private static final String TICK_KEY = "bi:store:display:tick";
    /**
     * tick 状态 hash 字段名
     */
    private static final String LAST_FIRE_FIELD = "last_fire";

    private final RedissonClient redissonClient;
    private final StoreDisplayDomain storeDisplayDomain;
    private final StoreStatPushApi storeStatPushApi;

    private ScheduledExecutorService executor;

    /**
     * 启动每秒 tick
     */
    @PostConstruct
    public void start() {
        executor = Executors.newSingleThreadScheduledExecutor(Thread.ofVirtual().name("bi-store-growth").factory());
        executor.scheduleAtFixedRate(this::tick, 1, 1, TimeUnit.SECONDS);
        log.info("门店演示数据累加调度器已启动");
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
     * 单次 tick: 持锁检查累加节奏到点情况, 抽中 dataflow 类指标发布推送触发信号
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
            if (growTickIfDue()) {
                storeStatPushApi.publishPush();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException e) {
            log.warn("门店演示数据累加 tick 异常", e);
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * 到点累加一块演示值
     *
     * @return 本块累加是否抽中 dataflow 类指标
     */
    private boolean growTickIfDue() {
        StoreDisplayPaceDTO pace = storeDisplayDomain.getPace();
        // 节奏未配置/间隔非正 视为永不触发
        if (pace == null || pace.getIntervalSeconds() == null || pace.getIntervalSeconds() <= 0) {
            return false;
        }
        long now = System.currentTimeMillis();
        Object lastFire = RedisUtil.hGet(TICK_KEY, LAST_FIRE_FIELD);
        Long lastFireMillis = lastFire == null ? null : Long.valueOf(lastFire.toString());
        if (!due(lastFireMillis, now, pace.getIntervalSeconds())) {
            return false;
        }
        // 先写回触发时间再累加: 宕机重启不补触发, 慢执行不重复入队
        RedisUtil.hSet(TICK_KEY, LAST_FIRE_FIELD, now);
        return storeDisplayDomain.growTick();
    }

    /**
     * 累加到点判定
     *
     * @param lastFireMillis  上次触发 epoch millis, 首次为 null
     * @param nowMillis       当前 epoch millis
     * @param intervalSeconds 触发间隔秒数(调用方保证非空且为正)
     * @return 首次或距上次触发达到间隔秒数即到点
     */
    static boolean due(Long lastFireMillis, long nowMillis, long intervalSeconds) {
        return lastFireMillis == null || nowMillis - lastFireMillis >= intervalSeconds * 1000;
    }
}
