package com.newzkl.platform.plugin.bi.model.req;

import com.newzkl.platform.plugin.bi.model.enums.BiClientEventGroup;
import com.newzkl.platform.plugin.bi.model.enums.BiClientEventType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 客户端 BI 事件上报请求
 *
 * <p>videoId 按 eventGroup 解释：SPU_VIDEO 为 content.video.id，COURSE_VIDEO 为课程侧素材/章节标识。
 * SPU_VIDEO 的播放 PAUSE/EXIT 使用 session 内累计实际观看时长，EXIT 以 ended 区分自然结束。</p>
 */
@Data
public class BiEventReportReq implements Serializable {

    /**
     * 事件类型
     */
    @NotNull
    private BiClientEventType eventType;

    /**
     * 事件业务分组
     */
    @NotNull
    private BiClientEventGroup eventGroup;

    /**
     * 视频或课程侧素材标识
     */
    private Long videoId;

    /**
     * 商品主键, GOODS + GOODS_VISIT 类型时必填
     */
    private Long spuId;

    /**
     * 前端业务事件发生时间; 为空时退化为服务器当前时间
     */
    private LocalDateTime eventTime;

    /**
     * 播放会话ID, 前端每次播放开始时生成 UUID
     */
    private String sessionId;

    /**
     * 课程为本次观看时长增量，SPU_VIDEO 为 session 内累计实际观看时长，单位秒
     */
    private Integer watchDuration;

    /**
     * 当前或最大播放位置, 单位秒
     */
    private Integer playPosition;

    /**
     * 播放器是否自然结束; VIDEO_EXIT 时用于判断完播
     */
    private Boolean ended;

    /**
     * 门店主键, STORE_FLOW 组事件必填; GOODS + GOODS_VISIT 类型携带时双落门店维度
     */
    private Long storeId;

    /**
     * 页面/来源标识, PAGE_EXPOSE 口径的来源区分(集市门店商品/短视频曝光/商品推荐/门店曝光等, 后端宽松接收前端枚举)
     */
    private String page;
}
