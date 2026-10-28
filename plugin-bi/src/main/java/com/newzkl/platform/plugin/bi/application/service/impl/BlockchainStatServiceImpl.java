package com.newzkl.platform.plugin.bi.application.service.impl;

import com.newzkl.platform.plugin.bi.action.config.BiProperties;
import com.newzkl.platform.plugin.bi.application.service.BlockchainStatService;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.service.BlockchainStatDomain;
import com.newzkl.platform.plugin.bi.model.res.admin.BlockchainOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.EvidenceDataStatRes;
import com.newzkl.platform.plugin.bi.model.res.admin.VerifyQueryStatRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 存证链统计应用服务实现(平台端)
 *
 * <p>查询结果按知链存证缓存 TTL 缓存, 缓存键为本地常量, 不扩展 Base 的缓存键枚举。</p>
 */
@Service
@RequiredArgsConstructor
public class BlockchainStatServiceImpl implements BlockchainStatService {

    private static final String CACHE_KEY_OVERVIEW = "bi:admin:blockchain:overview";

    private static final String CACHE_KEY_EVIDENCE = "bi:admin:blockchain:evidence";

    private static final String CACHE_KEY_VERIFY = "bi:admin:blockchain:verify";

    private final BlockchainStatDomain blockchainStatDomain;

    @Override
    public BlockchainOverviewRes overview() {
        return BiCache.getOrSet(CACHE_KEY_OVERVIEW, BiProperties.evidenceCacheTtl,
                blockchainStatDomain::overview);
    }

    @Override
    public EvidenceDataStatRes evidenceStatistics() {
        return BiCache.getOrSet(CACHE_KEY_EVIDENCE, BiProperties.evidenceCacheTtl,
                blockchainStatDomain::evidenceStatistics);
    }

    @Override
    public VerifyQueryStatRes verifyStatistics() {
        return BiCache.getOrSet(CACHE_KEY_VERIFY, BiProperties.evidenceCacheTtl,
                blockchainStatDomain::verifyStatistics);
    }
}
