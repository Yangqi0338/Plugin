package com.newzkl.platform.plugin.bi.model.res.supplier;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 每日销售数据分页
 */
@Data
public class SupplierDailySalesRes implements Serializable {

    /**
     * 总条数
     */
    private Long total = 0L;

    /**
     * 当前页数据
     */
    private List<SupplierDailySalesItemRes> list = new ArrayList<>();

    /**
     * 每日销售数据项
     */
    @Data
    public static class SupplierDailySalesItemRes implements Serializable {

        /**
         * 日期
         *
         * @ext 格式 yyyy-MM-dd
         */
        private String date;

        /**
         * 销量
         */
        private BigDecimal salesQty = BigDecimal.ZERO;

        /**
         * 销售额
         *
         * @ext 单位分
         */
        private Money salesAmount = Money.ZERO;

        /**
         * 客单价
         *
         * @ext 单位分
         */
        private Money avgOrderAmount;

        /**
         * 订单数
         */
        private Integer orderCount = 0;

        /**
         * 退款金额
         *
         * @ext 单位分
         */
        private Money refundAmount = Money.ZERO;

        /**
         * 退款单数
         */
        private Integer refundOrderCount = 0;

        /**
         * 渠道商数
         *
         * @ext 支付成功订单按渠道商ID去重
         */
        private Integer channelCount = 0;

        /**
         * 商品数
         */
        private Integer spuCount = 0;

        /**
         * 品牌数
         */
        private Integer brandCount = 0;
    }
}
