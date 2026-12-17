package com.newzkl.platform.plugin.bi.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户行为数据集存证事件(免费存证)
 *
 * <p>C 端行为上报链路(商品浏览/短视频有效播放)发布, 经上链节点 handler 回查会员档案
 * 定位归属渠道商并组装展示快照, 负载自包含行为字段</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BehaviorDatasetEvent implements Serializable {

    /**
     * 事件标识 (存证业务编号, 按 行为类型+会员+对象+时间/会话 生成, 重发幂等)
     */
    private String eventId;

    /**
     * 行为会员id (归属主体, 消费端据此反查归属渠道商)
     */
    private Long memberId;

    /**
     * 行为类型 (GOODS_VISIT 商品详情浏览 / VIDEO_EFFECTIVE_PLAY 短视频有效播放)
     */
    private String behaviorType;

    /**
     * 关联对象类型 (SPU 商品 / VIDEO 短视频)
     */
    private String objectType;

    /**
     * 关联对象标识 (spuId / videoId)
     */
    private String objectId;

    /**
     * 业务真实发生时间(行为发生时刻)
     */
    private LocalDateTime occurredAt;

    /**
     * 浏览时长(秒, 可空)
     */
    private Integer watchDuration;

    /**
     * 前端会话标识 (可空)
     */
    private String sessionId;
}
