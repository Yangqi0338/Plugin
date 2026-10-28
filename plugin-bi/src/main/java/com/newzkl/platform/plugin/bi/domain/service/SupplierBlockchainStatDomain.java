package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierEvidenceDataStatRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierEvidenceOverviewRes;

/**
 * 供应商端存证链统计领域服务
 */
public interface SupplierBlockchainStatDomain {

    /**
     * 供应商存证链总览统计
     *
     * @param supplierId 当前登录供应商账号(数据隔离键), 为空时 fail-closed 返回空结果
     * @return 累计存证/今日/昨日/已签发证书/累计核验查询
     */
    SupplierEvidenceOverviewRes overview(Long supplierId);

    /**
     * 供应商存证数据统计
     *
     * @param supplierId 当前登录供应商账号(数据隔离键), 为空时 fail-closed 返回空结果
     * @return 类型分布(累计) + 近 30 天趋势
     */
    SupplierEvidenceDataStatRes evidenceStatistics(Long supplierId);
}
