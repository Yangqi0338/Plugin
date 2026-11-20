package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 供应商视频素材宽表业务字段
 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class VideoMaterialFieldsDO extends BIBaseDO {

    /** 视频主键 */
    protected Long videoId;

    /** 素材主键 */
    protected Long materialId;

    /** 播放访客标识 */
    protected String visitorId;

    /** 短视频数量增量 */
    protected Long materialCount;

    /** 关联商品数增量 */
    protected Long relationCount;

    /** 正常视频引用数增量 */
    protected Long videoReferenceCount;

    /** 视频归因成交金额增量 */
    protected Money payAmount;

    /** 视频归因退款金额增量 */
    protected Money refundAmount;

    /** 商品曝光次数增量 */
    protected Long exposureCount;

    /** 视频播放 PV 增量 */
    protected Long playPv;

    /** 有效播放数增量 */
    protected Long effectivePlayCount;

    /** 完播数增量 */
    protected Long finishedPlayCount;

    /** 商品点击数增量 */
    protected Long productClickCount;

    /** 点赞数增量 */
    protected Long likeCount;

    /** 评论数增量 */
    protected Long commentCount;

    /** 成交订单数增量 */
    protected Long dealOrderCount;

    /** 素材引流成交金额增量 */
    protected Money attributedPayAmount;
}
