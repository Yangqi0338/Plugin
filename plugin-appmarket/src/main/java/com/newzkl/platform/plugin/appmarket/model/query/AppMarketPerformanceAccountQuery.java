package com.newzkl.platform.plugin.appmarket.model.query;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 账户业绩明细查询
 *
 * <p>账号必填, 月份区间按结算周期 yyyy-MM 过滤</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppMarketPerformanceAccountQuery extends BizPageQuery {

    /**
     * 应用类型
     */
    private AppMarketEnum.AppType appType;

    /**
     * 起始结算周期
     * @ext yyyy-MM, 含
     */
    private String startMonth;

    /**
     * 结束结算周期
     * @ext yyyy-MM, 含
     */
    private String endMonth;
}
