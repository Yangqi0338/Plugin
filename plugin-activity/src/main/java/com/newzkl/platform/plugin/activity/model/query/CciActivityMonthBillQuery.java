package com.newzkl.platform.plugin.activity.model.query;

import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * CCI 活动月账单查询
 *
 * <p>全局单账单 (不分活动), 查询条件只留结算周期与账单状态 (office-hours 分歧1 裁定)</p>
 *
 * @author noah
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CciActivityMonthBillQuery extends PageQuery {

    /**
     * 结算周期
     * @ext 格式 yyyy-MM (如 2026-11), 模糊匹配
     */
    private String billMonth;

    /**
     * 账单状态
     */
    private CciActivityEnum.BillState state;
}
