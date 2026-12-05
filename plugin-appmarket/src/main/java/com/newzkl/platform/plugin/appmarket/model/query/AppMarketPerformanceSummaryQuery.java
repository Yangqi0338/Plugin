package com.newzkl.platform.plugin.appmarket.model.query;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 全员业绩汇总查询
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppMarketPerformanceSummaryQuery extends BizPageQuery {

    /**
     * 应用类型
     */
    @NotNull
    private AppMarketEnum.AppType appType;

    /**
     * 结算周期
     * @ext yyyy-MM
     */
    @NotBlank
    private String billMonth;
}
