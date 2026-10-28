package com.newzkl.platform.plugin.bi.application.service;

import com.newzkl.platform.plugin.bi.model.res.admin.BlockchainOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.EvidenceDataStatRes;
import com.newzkl.platform.plugin.bi.model.res.admin.VerifyQueryStatRes;

/**
 * 存证链统计应用服务(平台端)
 */
public interface BlockchainStatService {

    /**
     * 存证链总览统计
     *
     * @return 总览 KPI
     */
    BlockchainOverviewRes overview();

    /**
     * 存证链存证数据统计
     *
     * @return 类型分布 + 近 30 天趋势
     */
    EvidenceDataStatRes evidenceStatistics();

    /**
     * 存证链核验查询统计
     *
     * @return 今日/昨日核验、通过率、异常拦截、渠道分布
     */
    VerifyQueryStatRes verifyStatistics();
}
