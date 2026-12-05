package com.newzkl.platform.plugin.appmarket.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

/**
 * 全员业绩汇总
 *
 * @author noah
 */
@Data
public class AppMarketPerformanceSummaryDTO {

    /**
     * 业绩归属人账号
     */
    private Long accountId;

    /**
     * 个人业绩合计
     */
    private Money personalAmount;

    /**
     * 直推业绩合计
     */
    private Money directAmount;

    /**
     * 团队业绩合计
     * @ext 个人业绩 + 直推业绩
     */
    private Money teamAmount;
}
