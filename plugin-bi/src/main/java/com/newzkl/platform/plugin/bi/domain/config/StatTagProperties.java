package com.newzkl.platform.plugin.bi.domain.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

/**
 * 统计标签配置属性
 *
 * <p>前缀 {@code platform.goods.stat-tag}, 未在外部配置时取本类默认值</p>
 */
@Configuration
@ConfigurationProperties(prefix = "platform.goods.stat-tag")
public class StatTagProperties {
    /**
     * 统计窗口(自然日)
     * @ext 取完整自然日, 结束日为昨天
     */
    public static Integer windowDays = 30;
    /**
     * 热卖有效支付订单数下限
     */
    public static Integer hotSaleMinOrders = 100;
    /**
     * 热卖类目排名前百分比
     */
    public static Integer hotSaleTopPercent = 20;
    /**
     * 低售后率有效支付订单数下限
     */
    public static Integer lowAfterSalesMinOrders = 50;
    /**
     * 低售后率上限(百分比)
     */
    public static BigDecimal lowAfterSalesMaxRate = new BigDecimal("5");
    /**
     * 标签有效期(小时)
     */
    public static Integer tagExpireHours = 48;

    public void setWindowDays(Integer windowDays) {
        if (windowDays != null) {
            StatTagProperties.windowDays = windowDays;
        }
    }

    public void setHotSaleMinOrders(Integer hotSaleMinOrders) {
        if (hotSaleMinOrders != null) {
            StatTagProperties.hotSaleMinOrders = hotSaleMinOrders;
        }
    }

    public void setHotSaleTopPercent(Integer hotSaleTopPercent) {
        if (hotSaleTopPercent != null) {
            StatTagProperties.hotSaleTopPercent = hotSaleTopPercent;
        }
    }

    public void setLowAfterSalesMinOrders(Integer lowAfterSalesMinOrders) {
        if (lowAfterSalesMinOrders != null) {
            StatTagProperties.lowAfterSalesMinOrders = lowAfterSalesMinOrders;
        }
    }

    public void setLowAfterSalesMaxRate(BigDecimal lowAfterSalesMaxRate) {
        if (lowAfterSalesMaxRate != null) {
            StatTagProperties.lowAfterSalesMaxRate = lowAfterSalesMaxRate;
        }
    }

    public void setTagExpireHours(Integer tagExpireHours) {
        if (tagExpireHours != null) {
            StatTagProperties.tagExpireHours = tagExpireHours;
        }
    }
}
