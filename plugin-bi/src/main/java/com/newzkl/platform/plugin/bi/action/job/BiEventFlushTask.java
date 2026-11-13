package com.newzkl.platform.plugin.bi.action.job;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.core.redis.utils.RedisListUtil;
import com.newzkl.platform.plugin.bi.domain.adapt.api.CourseWatchRecordApi;
import com.newzkl.platform.plugin.bi.model.dto.VideoWatchEvent;
import com.newzkl.platform.plugin.bi.model.enums.BiClientEventType;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * BI 事件统一刷库任务
 *
 * <p>扫描所有 {@link BiClientEventType.CacheStrategy#REDIS} 策略的事件类型,
 * 从各自 Redis 缓冲队列拉取事件按类型分发处理。每个事件类型处理时加细粒度分布式锁。
 * XxlJob 调度间隔由平台统一配置(建议 30 秒)。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BiEventFlushTask {

    private final CourseWatchRecordApi courseWatchRecordApi;

    /** 单次拉取批处理上限 */
    private static final int BATCH_SIZE = 200;

    /**
     * BI 事件刷库
     *
     * <p>XxlJob 任务名 {@code biEventFlush}, 由 xxl-job 调度平台配置间隔(建议 30s);
     * 未接入 XxlJob 时不会自动触发, 可手动调用或接其他定时任务框架。</p>
     */
    @XxlJob("biEventFlush")
    public void flush() {
        for (BiClientEventType eventType : BiClientEventType.values()) {
            if (eventType.getCacheStrategy() != BiClientEventType.CacheStrategy.REDIS) {
                continue;
            }
            flushOneEventType(eventType);
        }
    }

    /**
     * 刷一个事件类型, 加细粒度锁
     */
    @DistributedLock(key = "'bi:event:flush:' + #eventType.name()")
    private void flushOneEventType(BiClientEventType eventType) {
        String bufferKey = RedisEnum.Key.BI_EVENT_BUFFER.getCode(eventType.name());
        List<VideoWatchEvent> batch = drainBatch(bufferKey);
        if (batch.isEmpty()) {
            return;
        }
        switch (eventType) {
            case VIDEO_PLAY, VIDEO_PAUSE, VIDEO_EXIT -> flushVideoWatch(batch);
            default -> log.warn("[BI][flush] 未支持的 REDIS 事件类型: {}", eventType);
        }
    }

    /**
     * 从 Redis 缓冲队列拉取一批事件
     */
    private List<VideoWatchEvent> drainBatch(String bufferKey) {
        List<VideoWatchEvent> batch = new ArrayList<>(BATCH_SIZE);
        for (int i = 0; i < BATCH_SIZE; i++) {
            String json = RedisListUtil.popFirst(bufferKey);
            if (json == null) {
                break;
            }
            try {
                batch.add(JSONUtil.toBean(json, VideoWatchEvent.class));
            } catch (Exception e) {
                log.error("[BI][flush] 事件反序列化失败, 丢弃: {}", json, e);
            }
        }
        return batch;
    }

    /**
     * 刷视频观看事件: 按 (userId, chapterId) 聚合后更新时长与位置
     */
    private void flushVideoWatch(List<VideoWatchEvent> batch) {
        Map<String, VideoWatchEvent> aggregated = aggregateVideoWatch(batch);
        int updated = 0;
        for (VideoWatchEvent event : aggregated.values()) {
            try {
                int rows = courseWatchRecordApi.updateDurationAndCache(
                        event.getUserId(), event.getCourseChapterId(),
                        event.getWatchDurationCentisecond(), event.getPlayPositionCentisecond());
                if (rows > 0) {
                    updated++;
                }
            } catch (Exception e) {
                log.error("[BI][video-flush] 刷库失败: userId={}, chapterId={}",
                        event.getUserId(), event.getCourseChapterId(), e);
            }
        }
        log.info("[BI][video-flush] 刷库完成: 拉取 {} 条, 聚合 {} 组, 更新 {} 条",
                batch.size(), aggregated.size(), updated);
    }

    /**
     * 按 (userId, courseChapterId) 聚合: 累加观看时长, 取最大播放位置
     */
    private Map<String, VideoWatchEvent> aggregateVideoWatch(List<VideoWatchEvent> batch) {
        Map<String, VideoWatchEvent> map = new HashMap<>(batch.size());
        for (VideoWatchEvent event : batch) {
            String key = event.getUserId() + ":" + event.getCourseChapterId();
            VideoWatchEvent merged = map.get(key);
            if (merged == null) {
                map.put(key, event);
                continue;
            }
            merged.setWatchDurationCentisecond(
                    merged.getWatchDurationCentisecond() + event.getWatchDurationCentisecond());
            if (event.getPlayPositionCentisecond() > merged.getPlayPositionCentisecond()) {
                merged.setPlayPositionCentisecond(event.getPlayPositionCentisecond());
            }
        }
        return map;
    }
}
