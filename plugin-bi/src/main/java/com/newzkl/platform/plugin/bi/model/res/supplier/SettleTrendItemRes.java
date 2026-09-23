package com.newzkl.platform.plugin.bi.model.res.supplier;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 供应商供货结算趋势项
 *
 * <p>柱状图数据点: 月份(x 轴) + 结算金额(y 轴)</p>
 */
@Data
public class SettleTrendItemRes implements Serializable {

    /** 月份(yyyy-MM, 前端按视图需要自行组装展示文案)
     */
    private String month;

    /** 结算金额
     * @ext 单位元(宽表按万元存, 出参已归一为元); 按 month 分组 SUM
     */
    private Money amount;
}