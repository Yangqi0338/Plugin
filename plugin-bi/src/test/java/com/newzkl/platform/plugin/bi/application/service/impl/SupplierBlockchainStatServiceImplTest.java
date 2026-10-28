package com.newzkl.platform.plugin.bi.application.service.impl;

import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.plugin.bi.action.config.BiProperties;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.service.SupplierBlockchainStatDomain;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierEvidenceDataStatRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierEvidenceOverviewRes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * {@code SupplierBlockchainStatServiceImpl} 供应商隔离与缓存键测试
 *
 * <p>锁定: 缓存键带当前供应商账号(避免多供应商串号); 账号缺失时 fail-closed 调 domain 空账号分支,
 * 且不读写缓存。</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("供应商存证统计应用服务隔离")
class SupplierBlockchainStatServiceImplTest {

    private static final Long SUPPLIER_ID = 7L;

    @Mock
    private SupplierBlockchainStatDomain supplierBlockchainStatDomain;

    private SupplierBlockchainStatServiceImpl supplierBlockchainStatService;

    @BeforeEach
    void setUp() {
        supplierBlockchainStatService = new SupplierBlockchainStatServiceImpl(supplierBlockchainStatDomain);
    }

    @Test
    @DisplayName("总览缓存键包含当前供应商账号")
    void shouldCacheOverviewByAccount() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
             MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SUPPLIER_ID);
            SupplierEvidenceOverviewRes expected = new SupplierEvidenceOverviewRes();
            cache.when(() -> BiCache.getOrSet(eq("bi:supplier:blockchain:overview:7"), anyLong(), any()))
                    .thenReturn(expected);

            assertSame(expected, supplierBlockchainStatService.overview());

            cache.verify(() -> BiCache.getOrSet(eq("bi:supplier:blockchain:overview:7"),
                    eq(BiProperties.evidenceCacheTtl), any()));
            verifyNoInteractions(supplierBlockchainStatDomain);
        }
    }

    @Test
    @DisplayName("存证数据缓存键包含当前供应商账号")
    void shouldCacheEvidenceByAccount() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
             MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SUPPLIER_ID);
            SupplierEvidenceDataStatRes expected = new SupplierEvidenceDataStatRes();
            cache.when(() -> BiCache.getOrSet(eq("bi:supplier:blockchain:evidence:7"), anyLong(), any()))
                    .thenReturn(expected);

            assertSame(expected, supplierBlockchainStatService.evidenceStatistics());

            cache.verify(() -> BiCache.getOrSet(eq("bi:supplier:blockchain:evidence:7"),
                    eq(BiProperties.evidenceCacheTtl), any()));
            verifyNoInteractions(supplierBlockchainStatDomain);
        }
    }

    @Test
    @DisplayName("总览账号缺失时 fail-closed 且不使用缓存")
    void shouldFailClosedOverviewWhenAccountMissing() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
             MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(null);

            supplierBlockchainStatService.overview();

            verify(supplierBlockchainStatDomain).overview(isNull());
            cache.verifyNoInteractions();
        }
    }

    @Test
    @DisplayName("存证数据账号缺失时 fail-closed 且不使用缓存")
    void shouldFailClosedEvidenceWhenAccountMissing() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
             MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(null);

            supplierBlockchainStatService.evidenceStatistics();

            verify(supplierBlockchainStatDomain).evidenceStatistics(isNull());
            cache.verifyNoInteractions();
        }
    }
}
