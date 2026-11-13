package com.newzkl.platform.plugin.bi.model.dto;

import com.newzkl.platform.plugin.bi.model.enums.BiClientEventType;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 视频观看事件 DTO
 *
 * <p>Redis 缓冲层序列化单元。存储前端上报的播放/暂停/退出事件,
 * 由 {@code VideoWatchFlushTask} 批量消费后写入观看记录 DB。
 * 时长字段单位统一为百分秒, 与 {@code CourseChapterWatchRecordDO} 对齐。</p>
 */
@Data
public class VideoWatchEvent implements Serializable {

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 章节ID
     */
    private Long courseChapterId;

    /**
     * 播放会话ID, 由前端每次播放开始时生成 UUID, 用于幂等 eventId 构造
     */
    private String sessionId;

    /**
     * 事件类型: VIDEO_PLAY / VIDEO_PAUSE / VIDEO_EXIT
     */
    private BiClientEventType eventType;

    /**
     * 业务事件发生时间
     */
    private LocalDateTime eventTime;

    /**
     * 本次观看时长增量, 单位百分秒; VIDEO_EXIT 时有值, 其余为 0
     */
    private int watchDurationCentisecond;

    /**
     * 当前播放位置, 单位百分秒; VIDEO_EXIT 时有值, 其余为 0
     */
    private int playPositionCentisecond;
}
