package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.course.domain.adapt.repository.CourseChapterWatchRecordRepository;
import com.newzkl.platform.base.biz.course.model.watch.res.CourseChapterWatchRecordRes;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.plugin.bi.domain.adapt.api.CourseWatchRecordApi;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 课程章节观看记录出站端口实现
 *
 * <p>直接注入 biz-course 领域仓储端口(非 infra 实现), 通过接口调用更新观看时长与播放位置。
 * Redis 缓存 key: {@code course:watch:record:{userId}:{chapterId}}, Hash 结构存储三字段
 * (watchDuration/playPosition/totalWatchTimes), TTL 1 小时。</p>
 */
@Component
@RequiredArgsConstructor
public class CourseWatchRecordApiImpl implements CourseWatchRecordApi {

    private final CourseChapterWatchRecordRepository courseChapterWatchRecordRepository;

    /** Redis Hash 字段名 */
    private static final String FIELD_WATCH_DURATION = "watchDuration";
    private static final String FIELD_PLAY_POSITION = "playPosition";
    private static final String FIELD_TOTAL_TIMES = "totalTimes";

    /** Redis 缓存 TTL(秒) */
    private static final long CACHE_TTL_SECONDS = 3600;

    @Override
    public int updateDurationAndCache(Long userId, Long courseChapterId,
                                      int watchDurationDeltaCentisecond, int lastWatchPositionCentisecond) {
        int rows = courseChapterWatchRecordRepository.updateDuration(
                userId, courseChapterId, watchDurationDeltaCentisecond, lastWatchPositionCentisecond);
        if (rows > 0) {
            // 更新成功, 刷新 Redis 缓存
            CourseChapterWatchRecordRes record = courseChapterWatchRecordRepository
                    .getByUserIdAndChapterId(userId, courseChapterId);
            if (record != null) {
                cacheRecord(userId, courseChapterId, record);
            }
        }
        return rows;
    }

    @Override
    public CourseChapterWatchRecordRes getWithCache(Long userId, Long courseChapterId) {
        if (userId == null || courseChapterId == null) {
            return null;
        }
        String cacheKey = RedisEnum.Key.COURSE_CHAPTER_WATCH_RECORD.getCode(
                String.valueOf(userId), String.valueOf(courseChapterId));
        // 先查 Redis
        Integer watchDuration = RedisUtil.hGet(cacheKey, FIELD_WATCH_DURATION);
        if (watchDuration != null) {
            // Cache hit, 从 Redis 构造对象
            CourseChapterWatchRecordRes res = new CourseChapterWatchRecordRes();
            res.setUserId(userId);
            res.setCourseChapterId(courseChapterId);
            res.setWatchDurationCentisecond(watchDuration);
            Integer playPosition = RedisUtil.hGet(cacheKey, FIELD_PLAY_POSITION);
            res.setLastWatchPositionCentisecond(playPosition != null ? playPosition : 0);
            Integer totalTimes = RedisUtil.hGet(cacheKey, FIELD_TOTAL_TIMES);
            res.setTotalWatchTimes(totalTimes != null ? totalTimes : 0);
            return res;
        }
        // Cache miss, 穿透查 DB
        CourseChapterWatchRecordRes record = courseChapterWatchRecordRepository
                .getByUserIdAndChapterId(userId, courseChapterId);
        if (record != null) {
            cacheRecord(userId, courseChapterId, record);
        }
        return record;
    }

    /**
     * 回种 Redis 缓存
     */
    private void cacheRecord(Long userId, Long courseChapterId, CourseChapterWatchRecordRes record) {
        String cacheKey = RedisEnum.Key.COURSE_CHAPTER_WATCH_RECORD.getCode(
                String.valueOf(userId), String.valueOf(courseChapterId));
        RedisUtil.hSet(cacheKey, FIELD_WATCH_DURATION,
                record.getWatchDurationCentisecond() != null ? record.getWatchDurationCentisecond() : 0);
        RedisUtil.hSet(cacheKey, FIELD_PLAY_POSITION,
                record.getLastWatchPositionCentisecond() != null ? record.getLastWatchPositionCentisecond() : 0);
        RedisUtil.hSet(cacheKey, FIELD_TOTAL_TIMES,
                record.getTotalWatchTimes() != null ? record.getTotalWatchTimes() : 0);
        RedisUtil.expire(cacheKey, CACHE_TTL_SECONDS, TimeUnit.SECONDS);
    }
}
