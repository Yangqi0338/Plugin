package com.newzkl.platform.plugin.activity.model.query;

import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * CCI 月账单人员明细查询
 *
 * @author noah
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CciBillUserQuery extends PageQuery {

    /**
     * 结算单ID
     * @ext 账单行主键, 明细按单查询
     */
    @NotNull
    private Long billId;

    /**
     * 账号ID
     * @ext 精确匹配, 可空 (空查全量)
     */
    private Long accountId;
}
