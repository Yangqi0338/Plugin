package com.newzkl.platform.plugin.bi.model.res.store;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 门店近 30 天交易趋势(数字门店 App 折线图)
 */
@Data
public class StoreHomeTrendRes implements Serializable {

    /**
     * 趋势点列表, 近 30 天含今日, 缺失日期补 0
     */
    private List<TrendPoint> points = new ArrayList<>();

    /**
     * 趋势点
     */
    @Data
    public static class TrendPoint implements Serializable {

        /**
         * 业务日期 yyyy-MM-dd
         */
        private String date;

        /**
         * 支付订单数(按订单ID去重)
         */
        private Integer orderCount = 0;

        /**
         * 支付金额
         *
         * @ext 单位分
         */
        private Money payAmount = Money.ZERO;
    }
}
