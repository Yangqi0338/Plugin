package com.newzkl.platform.plugin.bi.model.res.channel;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 渠道商交易走势项
 *
 * <p>折线图数据点: 趋势日(x 轴标识) + 销售额 + 订单数; 本周为周一~周日, 本月为 1~N 日</p>
 */
@Data
public class TradeTrendItemRes implements Serializable {

    /** 趋势日标识(本周: 周一/周二/...; 本月: 1/2/...日)
     */
    private String label;

    /** 销售额
     * @ext 单位元; 按趋势日分组 SUM
     */
    private Money salesAmount;

    /** 订单数
     */
    private Integer orderCount;
}