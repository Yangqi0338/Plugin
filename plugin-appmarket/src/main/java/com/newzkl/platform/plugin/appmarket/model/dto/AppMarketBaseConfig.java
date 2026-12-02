package com.newzkl.platform.plugin.appmarket.model.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 应用类型基础配置
 *
 * <p>按应用类型唯一, 该类型下全部活动共享</p>
 *
 * @author noah
 */
@Data
public class AppMarketBaseConfig {

    /**
     * 月度分红比例
     * @ext 0-1 小数, 5% 存 0.05
     */
    private BigDecimal monthlyDividendRatio;
}
