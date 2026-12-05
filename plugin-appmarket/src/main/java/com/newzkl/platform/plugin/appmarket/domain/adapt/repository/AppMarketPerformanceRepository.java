package com.newzkl.platform.plugin.appmarket.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketPerformanceDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketPerformanceSummaryDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketPerformanceAccountQuery;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketPerformanceSummaryQuery;

import java.util.List;

/**
 * 应用市场业绩记录仓储
 *
 * @author noah
 */
public interface AppMarketPerformanceRepository {

    /**
     * 判断业绩记录是否已存在
     *
     * @param eventId 业务事件号
     * @param appId 应用ID
     * @param perfType 业绩类型
     * @param benefitAccountId 业绩归属人
     * @param source 业绩来源
     * @return 已存在返回 true
     */
    boolean exists(String eventId, Long appId, AppMarketEnum.PerformanceType perfType,
                   Long benefitAccountId, AppMarketEnum.PerformanceSource source);

    /**
     * 新增业绩记录
     *
     * @param performance 业绩记录
     * @return 新记录主键
     */
    Long save(AppMarketPerformanceDTO performance);

    /**
     * 账户业绩明细分页
     *
     * @param query 查询条件
     * @return 明细分页, 按支付时间倒序
     */
    Page<AppMarketPerformanceDTO> pageAccount(AppMarketPerformanceAccountQuery query);

    /**
     * 全员业绩汇总分页
     *
     * @param query 查询条件
     * @return 按归属人分组的个人 / 直推 / 团队业绩分页
     */
    Page<AppMarketPerformanceSummaryDTO> summaryPage(AppMarketPerformanceSummaryQuery query);

    /**
     * 按应用类型与结算周期汇总全部归属人业绩
     *
     * @param appType 应用类型
     * @param billMonth 结算周期
     * @return 归属人业绩汇总, 无数据返回空列表
     */
    List<AppMarketPerformanceSummaryDTO> summarize(AppMarketEnum.AppType appType, String billMonth);
}
