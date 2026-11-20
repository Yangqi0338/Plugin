package com.newzkl.platform.plugin.bi.model.enums;

/**
 * 客户端 BI 事件类型
 *
 * <p>仅接收客户端可上报的事件, 与内部 BiEventType 解耦。
 * 每种事件类型显式声明业务分组和中间层策略({@link CacheStrategy})。
 * REDIS 策略的刷库间隔由 XxlJob 调度平台统一控制, 不在枚举中硬编码。</p>
 */
public enum BiClientEventType {

    /** 商品详情访问: 直写 DWS 宽表 */
    GOODS_VISIT(BiClientEventGroup.GOODS, CacheStrategy.DWS),

    /** 商品短视频商品窗曝光 */
    SPU_VIDEO_GOODS_EXPOSURE(BiClientEventGroup.SPU_VIDEO, CacheStrategy.DWS),

    /** 商品短视频播放会话 */
    SPU_VIDEO_PLAY(BiClientEventGroup.SPU_VIDEO, CacheStrategy.DWS),

    /** 商品短视频商品窗点击 */
    SPU_VIDEO_GOODS_CLICK(BiClientEventGroup.SPU_VIDEO, CacheStrategy.DWS),

    /** 商品短视频点赞 */
    SPU_VIDEO_LIKE(BiClientEventGroup.SPU_VIDEO, CacheStrategy.DWS),

    /** 商品短视频取消点赞 */
    SPU_VIDEO_UNLIKE(BiClientEventGroup.SPU_VIDEO, CacheStrategy.DWS),

    /** 商品短视频评论 */
    SPU_VIDEO_COMMENT(BiClientEventGroup.SPU_VIDEO, CacheStrategy.DWS),

    /** 视频章节开始播放: Redis 缓冲, 定时刷库 */
    VIDEO_PLAY(BiClientEventGroup.COURSE_VIDEO, CacheStrategy.REDIS),

    /** 视频章节暂停: Redis 缓冲, 定时刷库 */
    VIDEO_PAUSE(BiClientEventGroup.COURSE_VIDEO, CacheStrategy.REDIS),

    /** 视频章节退出/结束: Redis 缓冲, 定时刷库 */
    VIDEO_EXIT(BiClientEventGroup.COURSE_VIDEO, CacheStrategy.REDIS);

    /**
     * 事件业务分组
     */
    private final BiClientEventGroup eventGroup;

    /**
     * 中间层缓存策略
     *
     * <ul>
     *   <li>{@link CacheStrategy#DWS} — 直接写 DWS 实时/日宽表</li>
     *   <li>{@link CacheStrategy#REDIS} — 先写 Redis 缓冲, 由定时任务
     *       {@code BiEventFlushTask} 统一刷入业务 DB</li>
     * </ul>
     */
    private final CacheStrategy cacheStrategy;

    BiClientEventType(BiClientEventGroup eventGroup, CacheStrategy cacheStrategy) {
        this.eventGroup = eventGroup;
        this.cacheStrategy = cacheStrategy;
    }

    public BiClientEventGroup getEventGroup() {
        return eventGroup;
    }

    public CacheStrategy getCacheStrategy() {
        return cacheStrategy;
    }

    /**
     * 中间层缓存策略枚举
     */
    public enum CacheStrategy {
        /** 直写 DWS 宽表(实时表或日表), 适合聚合统计类事件 */
        DWS,
        /** Redis 缓冲后定时刷入业务 DB, 适合高频行为类事件(播放/暂停/退出) */
        REDIS
    }
}
