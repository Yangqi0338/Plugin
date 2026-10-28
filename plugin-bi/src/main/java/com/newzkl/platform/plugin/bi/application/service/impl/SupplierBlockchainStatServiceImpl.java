package com.newzkl.platform.plugin.bi.application.service.impl;

import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.plugin.bi.action.config.BiProperties;
import com.newzkl.platform.plugin.bi.application.service.SupplierBlockchainStatService;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.service.SupplierBlockchainStatDomain;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierEvidenceDataStatRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierEvidenceOverviewRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 供应商端存证链统计应用服务实现
 *
 * <p>按当前登录供应商账号隔离, 缓存键带账号; 账号缺失 fail-closed 返回空结果, 不查库不缓存。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierBlockchainStatServiceImpl implements SupplierBlockchainStatService {

    private static final String CACHE_KEY_OVERVIEW_PREFIX = "bi:supplier:blockchain:overview:";

    private static final String CACHE_KEY_EVIDENCE_PREFIX = "bi:supplier:blockchain:evidence:";

    private final SupplierBlockchainStatDomain supplierBlockchainStatDomain;

    @Override
    public SupplierEvidenceOverviewRes overview() {
        Long accountId = SecurityUtils.getAccountId();
        if (accountId == null) {
            log.warn("[BI][supplier][blockchain] 总览查询缺少供应商账号, fail-closed 返回空结果");
            return supplierBlockchainStatDomain.overview(null);
        }
        return BiCache.getOrSet(CACHE_KEY_OVERVIEW_PREFIX + accountId, BiProperties.evidenceCacheTtl,
                () -> supplierBlockchainStatDomain.overview(accountId));
    }

    @Override
    public SupplierEvidenceDataStatRes evidenceStatistics() {
        Long accountId = SecurityUtils.getAccountId();
        if (accountId == null) {
            log.warn("[BI][supplier][blockchain] 存证数据查询缺少供应商账号, fail-closed 返回空结果");
            return supplierBlockchainStatDomain.evidenceStatistics(null);
        }
        return BiCache.getOrSet(CACHE_KEY_EVIDENCE_PREFIX + accountId, BiProperties.evidenceCacheTtl,
                () -> supplierBlockchainStatDomain.evidenceStatistics(accountId));
    }
}
