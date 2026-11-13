package com.newzkl.platform.plugin.bi.domain.adapt.api;

import com.newzkl.platform.base.biz.course.model.watch.res.CourseChapterWatchRecordRes;

/**
 * 课程章节观看记录出站端口
 *
 * <p>plugin-bi 经此端口回调 biz-course 观看记录仓储, 用于视频观看时长刷库,
 * 避免直接依赖 biz-course domain 实现。实现方注入
 * {@code CourseChapterWatchRecordRepository}。</p>
 */
public interface CourseWatchRecordApi {

    /**
     * 累加观看时长并覆盖最新播放位置, 同步更新 Redis 缓存
     *
     * <p>采用累加语义: {@code watchDurationDeltaCentisecond} 在原值基础上加上增量;
     * {@code lastWatchPositionCentisecond} 直接覆盖为最新值。
     * 记录不存在时不创建(由 biz-course bufferWatch 侧负责首次记录创建)。
     * 更新成功后同步刷新 Redis 缓存 {@code course:watch:record:{userId}:{chapterId}}。</p>
     *
     * @param userId                       用户ID
     * @param courseChapterId              章节ID
     * @param watchDurationDeltaCentisecond 本次增量时长, 单位百分秒
     * @param lastWatchPositionCentisecond 最新播放位置, 单位百分秒
     * @return 影响行数; 0 表示记录不存在或无变化
     */
    int updateDurationAndCache(Long userId, Long courseChapterId,
                               int watchDurationDeltaCentisecond, int lastWatchPositionCentisecond);

    /**
     * 查观看记录, 优先 Redis, 穿透查 DB
     *
     * <p>先查 Redis {@code course:watch:record:{userId}:{chapterId}}, miss 时查 DB 并回种。
     * 用于 C 端详情页断点续播场景。</p>
     *
     * @param userId          用户ID
     * @param courseChapterId 章节ID
     * @return 观看记录, 不存在返回 null
     */
    CourseChapterWatchRecordRes getWithCache(Long userId, Long courseChapterId);
}
