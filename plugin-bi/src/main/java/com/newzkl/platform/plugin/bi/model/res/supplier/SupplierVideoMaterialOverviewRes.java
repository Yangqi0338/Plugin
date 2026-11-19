package com.newzkl.platform.plugin.bi.model.res.supplier;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 供应商视频素材经营总览
 */
@Data
public class SupplierVideoMaterialOverviewRes {

    /**
     * 统计天数
     */
    private Integer days = 7;

    /**
     * 短视频数量
     */
    private Long materialCount = 0L;

    /**
     * 关联商品数
     */
    private Long relationCount = 0L;

    /**
     * 正常视频引用数
     */
    private Long videoReferenceCount = 0L;

    /**
     * 视频归因成交金额
     */
    private Money payAmount = Money.ZERO;

    /**
     * 视频归因退款金额
     */
    private Money refundAmount = Money.ZERO;

    /**
     * 商品曝光次数
     */
    private Long exposureCount = 0L;

    /**
     * 今日视频归因成交金额
     */
    private Money todayPayAmount = Money.ZERO;

    /**
     * 今日视频归因退款金额
     */
    private Money todayRefundAmount = Money.ZERO;

    /**
     * 今日商品曝光次数
     */
    private Long todayExposureCount = 0L;

    /**
     * 今日成交金额较七天前变化百分比
     * @ext 七天前为零时为空
     */
    private BigDecimal payAmountCompareRatio;

    /**
     * 今日退款金额较七天前变化百分比
     * @ext 七天前为零时为空
     */
    private BigDecimal refundAmountCompareRatio;

    /**
     * 今日商品曝光较七天前变化百分比
     * @ext 七天前为零时为空
     */
    private BigDecimal exposureCompareRatio;
}
