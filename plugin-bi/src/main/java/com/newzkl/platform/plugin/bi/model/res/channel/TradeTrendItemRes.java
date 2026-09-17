package com.newzkl.platform.plugin.bi.model.res.channel;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 渠道商交易走势项
 *
 * <p>折线图数据点: 趋势日(x 轴标识) + 销售额(元) + 订单数。本周为周一~周日, 本月为 1~N 日</p>
 */
@Data
public class TradeTrendItemRes implements Serializable {

    /** 趋势日标识(本周: 周一/周二/...; 本月: 1/2/...日) */
    private String label;

    /** 销售额(元) */
    private BigDecimal salesAmount;

    /** 订单数 */
    private Integer orderCount;
}