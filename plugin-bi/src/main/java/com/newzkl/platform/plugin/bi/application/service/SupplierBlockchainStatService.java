package com.newzkl.platform.plugin.bi.application.service;

import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierEvidenceDataStatRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierEvidenceOverviewRes;

/**
 * 供应商端存证链统计应用服务
 */
public interface SupplierBlockchainStatService {

    /**
     * 供应商存证链总览统计
     *
     * @return 总览 KPI
     */
    SupplierEvidenceOverviewRes overview();

    /**
     * 供应商存证数据统计
     *
     * @return 类型分布 + 近 30 天趋势
     */
    SupplierEvidenceDataStatRes evidenceStatistics();
}
