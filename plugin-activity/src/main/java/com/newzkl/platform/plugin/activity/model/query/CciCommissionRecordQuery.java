package com.newzkl.platform.plugin.activity.model.query;

import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * CCI 分佣记录查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CciCommissionRecordQuery extends PageQuery {

    /**
     * 订单编号
     * @ext 精确匹配, 幂等查重用
     */
    private String orderNo;

    /**
     * 活动ID
     */
    private Long activityId;

    /**
     * 受益账号ID
     */
    private Long benefitAccountId;

    /**
     * 报单人账号ID
     */
    private Long reporterAccountId;

    /**
     * 代际
     */
    private Integer generation;

    /**
     * 入账状态
     */
    private CciActivityEnum.CommissionState state;
}
