package com.newzkl.platform.plugin.bi.model.res.supplier;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 供应商供货结算趋势项
 *
 * <p>柱状图数据点: 月份(x 轴) + 结算金额(万元, y 轴)。</p>
 */
@Data
public class SettleTrendItemRes implements Serializable {

    /** 月份(yyyy-MM, 前端按视图需要自行组装展示文案) */
    private String month;

    /** 结算金额(万元) */
    private BigDecimal amount;
}
