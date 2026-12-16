package com.newzkl.platform.plugin.bi.action.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.application.service.impl.MmtHomeServiceImpl;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.adapt.api.MmtHomeScopeApi;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeMonthTrendDomain;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeRankDomain;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeStatDomain;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeScope;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeWindow;
import com.newzkl.platform.plugin.bi.model.enums.MmtHomePeriod;
import com.newzkl.platform.plugin.bi.model.req.admin.MmtHomePeriodReq;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeOverviewRes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.Arrays;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MmtHomeControllerTest {

    @Mock
    private Environment environment;

    @Mock
    private MmtHomeScopeApi scopeApi;

    @Mock
    private MmtHomeStatDomain statDomain;

    @Mock
    private MmtHomeMonthTrendDomain monthTrendDomain;

    @Mock
    private MmtHomeRankDomain rankDomain;

    @Test
    void addsFourIndependentAdminQueriesAndPreservesOriginalHome() {
        var paths = Arrays.stream(AdminController.class.getDeclaredMethods())
                .map(m -> m.getAnnotation(PostMapping.class)).filter(Objects::nonNull)
                .flatMap(mapping -> Arrays.stream(mapping.value())).collect(Collectors.toSet());
        assertTrue(paths.contains("/home/overview"));
        assertTrue(paths.contains("/home/trend"));
        assertTrue(paths.contains("/home/month-summary"));
        assertArrayEquals(new AccountEnum.Client[]{AccountEnum.Client.ADMIN},
                AdminController.class.getAnnotation(RoleLimit.class).client());
        Set<String> mmtPaths = Arrays.stream(AdminController.class.getDeclaredMethods())
                .filter(m -> m.getName().startsWith("mmtHome"))
                .map(m -> m.getAnnotation(PostMapping.class))
                .filter(Objects::nonNull)
                .flatMap(mapping -> Arrays.stream(mapping.value()))
                .collect(Collectors.toSet());
        assertEquals(Set.of("/mmt/home/overview", "/mmt/home/month-trend", "/mmt/home/goods-top5",
                "/mmt/home/store-top5"), mmtPaths);
        for (String name : new String[]{"mmtHomeOverview", "mmtHomeMonthTrend", "mmtHomeGoodsTop5",
                "mmtHomeStoreTop5"}) {
            var method = Arrays.stream(AdminController.class.getDeclaredMethods())
                    .filter(m -> m.getName().equals(name)).findFirst().orElseThrow();
            RoleLimit methodLimit = method.getAnnotation(RoleLimit.class);
            if (methodLimit != null) {
                assertArrayEquals(new AccountEnum.Client[]{AccountEnum.Client.ADMIN}, methodLimit.client());
            } else {
                assertNull(methodLimit);
            }
        }
    }

    @Test
    void rejectsScmAndPlatformEntry() {
        for (String entry : new String[]{"scm", "platform"}) {
            when(environment.getProperty("spring.application.name")).thenReturn(entry);
            MmtHomeServiceImpl service = service();
            BusinessException error = assertThrows(BusinessException.class,
                    () -> service.overview(new MmtHomePeriodReq()));
            assertEquals(BaseErrorCode.NO_AUTH.getCode(), error.getCode());
            verifyNoInteractions(scopeApi, statDomain, monthTrendDomain, rankDomain);
        }
    }

    @Test
    void rejectsNonAdminLoginAndMissingLogin() {
        when(environment.getProperty("spring.application.name")).thenReturn("mmt");
        MmtHomeServiceImpl service = service();
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(1L);
            security.when(SecurityUtils::getClientOrNull).thenReturn(AccountEnum.Client.CHANNEL);
            BusinessException error = assertThrows(BusinessException.class,
                    () -> service.monthTrend());
            assertEquals(BaseErrorCode.NO_AUTH.getCode(), error.getCode());
        }
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(null);
            BusinessException error = assertThrows(BusinessException.class,
                    () -> service.goodsTop5(new MmtHomePeriodReq()));
            assertEquals(BaseErrorCode.NO_AUTH.getCode(), error.getCode());
        }
        verifyNoInteractions(scopeApi, statDomain, monthTrendDomain, rankDomain);
    }

    @Test
    void rejectsUnknownScopeParametersWithParamError() throws Exception {
        when(environment.getProperty("spring.application.name")).thenReturn("mmt");
        MmtHomePeriodReq req = new ObjectMapper().readValue(
                "{\"period\":\"TODAY\",\"storeId\":9,\"supplierId\":3}", MmtHomePeriodReq.class);
        MmtHomeServiceImpl service = service();
        try (MockedStatic<SecurityUtils> security = adminSecurity()) {
            BusinessException error = assertThrows(BusinessException.class, () -> service.overview(req));
            assertEquals(BaseErrorCode.PARAM.getCode(), error.getCode());
        }
        verifyNoInteractions(statDomain);
    }

    @Test
    void rejectsMissingScopeAndCachesAuthorizedOverview() {
        when(environment.getProperty("spring.application.name")).thenReturn("mmt");
        MmtHomeServiceImpl service = service();
        try (MockedStatic<SecurityUtils> security = adminSecurity()) {
            when(scopeApi.currentScope()).thenReturn(null);
            BusinessException error = assertThrows(BusinessException.class,
                    () -> service.overview(new MmtHomePeriodReq()));
            assertEquals(BaseErrorCode.NO_AUTH.getCode(), error.getCode());

            MmtHomeScope scope = new MmtHomeScope();
            scope.setStoreIds(Set.of(1L));
            scope.setChannelIds(Set.of(2L));
            when(scopeApi.currentScope()).thenReturn(scope);
            MmtHomeOverviewRes expected = new MmtHomeOverviewRes();
            when(statDomain.overview(org.mockito.ArgumentMatchers.eq(scope), org.mockito.ArgumentMatchers.any()))
                    .thenReturn(expected);
            try (MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
                cache.when(() -> BiCache.getOrSet(org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.any()))
                        .thenAnswer(invocation -> ((java.util.function.Supplier<?>) invocation.getArgument(2)).get());
                assertEquals(expected, service.overview(new MmtHomePeriodReq()));
                cache.verify(() -> BiCache.getOrSet(
                        org.mockito.ArgumentMatchers.startsWith("bi:mmt:home:v1:"),
                        org.mockito.ArgumentMatchers.eq(60L), org.mockito.ArgumentMatchers.any()));
            }
        }
    }

    private MmtHomeServiceImpl service() {
        return new MmtHomeServiceImpl(environment, scopeApi, statDomain, monthTrendDomain, rankDomain);
    }

    private MockedStatic<SecurityUtils> adminSecurity() {
        MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
        security.when(SecurityUtils::getAccountId).thenReturn(1L);
        security.when(SecurityUtils::getClientOrNull).thenReturn(AccountEnum.Client.ADMIN);
        return security;
    }
}
