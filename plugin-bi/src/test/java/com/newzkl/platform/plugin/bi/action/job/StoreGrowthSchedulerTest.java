package com.newzkl.platform.plugin.bi.action.job;

import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.adapt.api.StoreStatPushApi;
import com.newzkl.platform.plugin.bi.domain.service.StoreDisplayDomain;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayPaceDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@link StoreGrowthScheduler} 纯 Mockito 单测(不起 Spring)
 *
 * <p>覆盖:due 纯函数三态、先写回 last_fire 再执行 growTick 的顺序、
 * 间隔未到跳过、未抽中 dataflow 类指标静默、调度侧不驱逐缓存、节奏未配置永不触发、未抢到锁跳过</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("门店演示数据累加调度器")
class StoreGrowthSchedulerTest {

    private static final String LOCK_KEY = "bi:store:display:growth:lock";
    private static final String TICK_KEY = "bi:store:display:tick";
    private static final String LAST_FIRE_FIELD = "last_fire";

    @Mock
    private StoreDisplayDomain storeDisplayDomain;

    @Mock
    private StoreStatPushApi storeStatPushApi;

    @Mock
    private RLock lock;

    private StoreGrowthScheduler scheduler;

    @BeforeEach
    void setUp() throws InterruptedException {
        RedissonClient redissonClient = mock(RedissonClient.class);
        when(redissonClient.getLock(LOCK_KEY)).thenReturn(lock);
        when(lock.tryLock(0, 5, TimeUnit.SECONDS)).thenReturn(true);
        when(lock.isHeldByCurrentThread()).thenReturn(true);
        scheduler = new StoreGrowthScheduler(redissonClient, storeDisplayDomain, storeStatPushApi);
    }

    // ==================== due 纯函数 ====================

    @Test
    @DisplayName("due 纯函数: 首次无 last_fire 即到点")
    void dueReturnsTrueWhenLastFireAbsent() {
        assertTrue(StoreGrowthScheduler.due(null, 1000L, 3L));
    }

    @Test
    @DisplayName("due 纯函数: 距上次触发不足间隔秒数未到点")
    void dueReturnsFalseWithinInterval() {
        assertFalse(StoreGrowthScheduler.due(0L, 2999L, 3L));
    }

    @Test
    @DisplayName("due 纯函数: 距上次触发达到间隔秒数即到点")
    void dueReturnsTrueWhenIntervalElapsed() {
        assertTrue(StoreGrowthScheduler.due(0L, 3000L, 3L));
    }

    // ==================== tick 到点与写回顺序 ====================

    @Test
    @DisplayName("首次 tick 无 last_fire: 到点累加并推送")
    void firstTickDueWithoutLastFire() {
        when(storeDisplayDomain.getPace()).thenReturn(pace(3, 3));
        when(storeDisplayDomain.growTick()).thenReturn(true);

        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            scheduler.tick();

            redis.verify(() -> RedisUtil.hSet(eq(TICK_KEY), eq(LAST_FIRE_FIELD), any()));
        }
        verify(storeDisplayDomain).growTick();
        verify(storeStatPushApi).publishPush();
    }

    @Test
    @DisplayName("到点触发: 先写回 last_fire 再执行 growTick")
    void tickWritesBackBeforeGrowing() {
        when(storeDisplayDomain.getPace()).thenReturn(pace(3, 3));
        List<String> order = new ArrayList<>();

        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            // 上次触发时间取很久以前, 保证到点
            redis.when(() -> RedisUtil.hGet(eq(TICK_KEY), eq(LAST_FIRE_FIELD))).thenReturn(100L);
            redis.when(() -> RedisUtil.hSet(eq(TICK_KEY), eq(LAST_FIRE_FIELD), any()))
                    .thenAnswer(invocation -> {
                        order.add("writeback");
                        return null;
                    });
            when(storeDisplayDomain.growTick()).thenAnswer(invocation -> {
                order.add("growTick");
                return true;
            });

            scheduler.tick();
        }

        assertEquals(List.of("writeback", "growTick"), order);
        verify(storeStatPushApi).publishPush();
    }

    @Test
    @DisplayName("间隔未到: 不写回不累加不推送")
    void tickSkipsWithinInterval() {
        when(storeDisplayDomain.getPace()).thenReturn(pace(3, 3));

        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            redis.when(() -> RedisUtil.hGet(eq(TICK_KEY), eq(LAST_FIRE_FIELD)))
                    .thenReturn(System.currentTimeMillis() - 500);

            scheduler.tick();

            redis.verify(() -> RedisUtil.hSet(any(), any(), any()), never());
        }
        verify(storeDisplayDomain, never()).growTick();
        verifyNoInteractions(storeStatPushApi);
    }

    // ==================== 推送与缓存取舍 ====================

    @Test
    @DisplayName("累加未抽中 dataflow 类指标: 静默不推送")
    void tickSilentWhenNoDataflowHit() {
        when(storeDisplayDomain.getPace()).thenReturn(pace(3, 3));
        when(storeDisplayDomain.growTick()).thenReturn(false);

        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            scheduler.tick();
        }

        verify(storeStatPushApi, never()).publishPush();
    }

    @Test
    @DisplayName("调度侧不驱逐缓存: BI_STORE_DATAFLOW 清理由推送监听侧按连接门店执行")
    void tickDoesNotEvictCache() {
        when(storeDisplayDomain.getPace()).thenReturn(pace(3, 3));
        when(storeDisplayDomain.growTick()).thenReturn(true);

        try (MockedStatic<BiCache> cache = mockStatic(BiCache.class);
             MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            scheduler.tick();

            cache.verifyNoInteractions();
        }
        verify(storeStatPushApi).publishPush();
    }

    // ==================== 防御分支 ====================

    @Test
    @DisplayName("节奏未配置或间隔非正: 永不触发")
    void tickSkipsWhenPaceNotConfigured() {
        when(storeDisplayDomain.getPace()).thenReturn(pace(0, 3));

        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            scheduler.tick();

            redis.verify(() -> RedisUtil.hSet(any(), any(), any()), never());
        }
        verify(storeDisplayDomain, never()).growTick();

        when(storeDisplayDomain.getPace()).thenReturn(null);
        scheduler.tick();
        verify(storeDisplayDomain, never()).growTick();
        verifyNoInteractions(storeStatPushApi);
    }

    @Test
    @DisplayName("未抢到互斥锁: 本轮跳过")
    void tickSkipsWhenLockNotAcquired() throws InterruptedException {
        when(lock.tryLock(0, 5, TimeUnit.SECONDS)).thenReturn(false);
        when(storeDisplayDomain.getPace()).thenReturn(pace(3, 3));

        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            scheduler.tick();
        }

        verify(storeDisplayDomain, never()).growTick();
        verifyNoInteractions(storeStatPushApi);
    }

    private StoreDisplayPaceDTO pace(Integer intervalSeconds, Integer randomCount) {
        return StoreDisplayPaceDTO.builder().intervalSeconds(intervalSeconds).randomCount(randomCount).build();
    }
}
