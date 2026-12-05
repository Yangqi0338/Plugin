package com.newzkl.platform.plugin.appmarket.model.query;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 分红人员明细查询
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppMarketDividendUserBillQuery extends BizPageQuery {

    /**
     * 账单ID
     */
    @NotNull
    private Long billId;
}
