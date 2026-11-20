package com.newzkl.platform.plugin.bi.model.enums;

/**
 * 客户端 BI 事件类型
 *
 * <p>仅接收客户端可上报的事件, 与内部 BiEventType 解耦。
 * 每种事件类型声明中间层策略({@link CacheStrategy})。
 * REDIS 策略的刷库间隔由 XxlJob 调度平台统一控制, 不在枚举中硬编码。</p>
 */
public enum BiClientEventType {

    /** 商品详情访问: 直写 DWS 宽表 */
    GOODS_VISIT(CacheStrategy.DWS),

    /** 商品短视频商品窗曝光 */
    SPU_VIDEO_GOODS_EXPOSURE(CacheStrategy.DWS),

    /** 商品短视频播放会话 */
    SPU_VIDEO_PLAY(CacheStrategy.DWS),

    /** 商品短视频商品窗点击 */
    SPU_VIDEO_GOODS_CLICK(CacheStrategy.DWS),

    /** 商品短视频点赞 */
    SPU_VIDEO_LIKE(CacheStrategy.DWS),

    /** 商品短视频取消点赞 */
    SPU_VIDEO_UNLIKE(CacheStrategy.DWS),

    /** 商品短视频评论 */
    SPU_VIDEO_COMMENT(CacheStrategy.DWS),

    /** 视频章节开始播放: Redis 缓冲, 定时刷库 */
    VIDEO_PLAY(CacheStrategy.REDIS),

    /** 视频章节暂停: Redis 缓冲, 定时刷库 */
    VIDEO_PAUSE(CacheStrategy.REDIS),

    /** 视频章节退出/结束: Redis 缓冲, 定时刷库 */
    VIDEO_EXIT(CacheStrategy.REDIS);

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

    BiClientEventType(CacheStrategy cacheStrategy) {
        this.cacheStrategy = cacheStrategy;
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
