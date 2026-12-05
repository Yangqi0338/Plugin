package com.newzkl.platform.plugin.appmarket.model.query;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 分红账单查询
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppMarketDividendBillQuery extends BizPageQuery {

    /**
     * 应用类型
     */
    private AppMarketEnum.AppType appType;

    /**
     * 结算周期
     * @ext yyyy-MM
     */
    private String billMonth;

    /**
     * 账单状态
     */
    private AppMarketEnum.DividendBillState state;
}
