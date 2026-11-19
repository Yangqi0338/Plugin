package com.newzkl.platform.plugin.bi.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 视频素材统计信息
 */
@Data
public class VideoMaterialStatInfo {

    /**
     * 视频播放 PV
     */
    private Long playPv = 0L;

    /**
     * 视频播放 UV
     */
    private Long playUv = 0L;

    /**
     * 有效播放数
     */
    private Long effectivePlayCount = 0L;

    /**
     * 完播率百分比
     */
    private BigDecimal completionRate = BigDecimal.ZERO;

    /**
     * 商品点击率百分比
     */
    private BigDecimal productClickRate = BigDecimal.ZERO;

    /**
     * 点赞数
     */
    private Long likeCount = 0L;

    /**
     * 评论数
     */
    private Long commentCount = 0L;

    /**
     * 成交订单数
     */
    private Long dealOrderCount = 0L;

    /**
     * 引流成交金额
     */
    private Money attributedPayAmount = Money.ZERO;
}
