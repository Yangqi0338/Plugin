package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.res.admin.BlockchainOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.EvidenceDataStatRes;
import com.newzkl.platform.plugin.bi.model.res.admin.VerifyQueryStatRes;

/**
 * 存证链统计领域服务(平台端)
 */
public interface BlockchainStatDomain {

    /**
     * 存证链总览统计
     *
     * @return 累计存证/今日/昨日/已签发证书/累计核验查询
     */
    BlockchainOverviewRes overview();

    /**
     * 存证链存证数据统计
     *
     * @return 类型分布(累计) + 近 30 天趋势
     */
    EvidenceDataStatRes evidenceStatistics();

    /**
     * 存证链核验查询统计
     *
     * @return 今日/昨日核验、通过率、异常拦截、渠道分布
     */
    VerifyQueryStatRes verifyStatistics();
}
