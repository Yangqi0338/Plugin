package com.newzkl.platform.plugin.bi.model.req;

import com.newzkl.platform.plugin.bi.model.enums.BiClientEventType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 客户端 BI 事件上报请求
 *
 * <p>通用埋点上报入参, 不同 {@link BiClientEventType} 使用不同字段子集:
 * <ul>
 *   <li>{@code GOODS_VISIT}: {@code spuId} 必填</li>
 *   <li>{@code VIDEO_PLAY/PAUSE/EXIT}: {@code factId}(章节ID)、{@code sessionId} 必填;
 *       {@code VIDEO_EXIT} 时建议填 {@code watchDuration}、{@code playPosition}</li>
 *   <li>{@code SPU_VIDEO_*}: {@code materialId}、{@code spuId}、{@code sessionId} 必填;
 *       {@code SPU_VIDEO_PLAY} 可填 {@code playPosition}、{@code durationMs} 判断有效播放和完播</li>
 * </ul>
 * {@code eventTime} 为前端业务发生时间, 不填时退化为服务器当前时间。</p>
 */
@Data
public class BiEventReportReq implements Serializable {

    /**
     * 事件类型
     */
    @NotNull
    private BiClientEventType eventType;

    /**
     * 商品主键, GOODS_VISIT 类型时必填
     */
    private Long spuId;

    /**
     * 通用事实主键, 视频事件时为章节ID(courseChapterId)
     */
    private Long factId;

    /**
     * 素材主键, SPU_VIDEO 系列事件必填
     */
    private Long materialId;

    /**
     * 前端业务事件发生时间; 为空时退化为服务器当前时间
     */
    private LocalDateTime eventTime;

    /**
     * 播放会话ID, 前端每次播放开始时生成 UUID;
     * 用于构造幂等 eventId 防重放, 视频事件必填
     */
    private String sessionId;

    /**
     * 本次观看时长, 单位秒; VIDEO_EXIT 时填写
     */
    private Integer watchDuration;

    /**
     * 当前播放位置, 单位秒; VIDEO_EXIT 时填写, 用于断点续播
     */
    private Integer playPosition;

    /**
     * 视频总时长(毫秒), SPU_VIDEO_PLAY 判断有效播放和完播时使用
     */
    private Integer durationMs;
}
