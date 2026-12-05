package com.newzkl.platform.plugin.appmarket.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketPerformanceDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketPerformanceSummaryDTO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketPerformanceAccountQuery;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketPerformanceSummaryQuery;

/**
 * 应用市场业绩领域服务
 *
 * <p>支付成功时固化订单级业绩归属与门店资格事实; 不记录分红参数</p>
 *
 * @author noah
 */
public interface AppMarketPerformanceDomain {

    /**
     * 支付成功后写入应用订单的业绩记录
     *
     * <p>仅店铺分佣模板应用写账; 下单人与直接上级的门店资格按支付时点门店域判定</p>
     *
     * @param appOrder 命中的应用订单, 可空
     */
    void recordPayment(AppMarketAppOrderDTO appOrder);

    /**
     * 账户业绩明细分页
     *
     * @param query 查询条件
     * @return 业绩明细分页
     */
    Page<AppMarketPerformanceDTO> pageAccount(AppMarketPerformanceAccountQuery query);

    /**
     * 全员业绩汇总分页
     *
     * @param query 查询条件
     * @return 归属人业绩汇总分页
     */
    Page<AppMarketPerformanceSummaryDTO> summaryPage(AppMarketPerformanceSummaryQuery query);
}
