package com.newzkl.platform.plugin.bi.action.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.application.service.MmtHomeService;
import com.newzkl.platform.plugin.bi.application.service.impl.MmtHomeServiceImpl;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeMonthTrendDomain;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeRankDomain;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeStatDomain;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeTodoDomain;
import com.newzkl.platform.plugin.bi.model.req.admin.MmtHomePeriodReq;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeTodoRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtStoreRankRes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MmtHomeControllerTest {

    @Mock
    private MmtHomeStatDomain statDomain;

    @Mock
    private MmtHomeMonthTrendDomain monthTrendDomain;

    @Mock
    private MmtHomeRankDomain rankDomain;

    @Mock
    private MmtHomeTodoDomain todoDomain;

    @Test
    void declaresFiveMmtHomeEndpointsOnDedicatedController() {
        RequestMapping mapping = MmtHomeController.class.getAnnotation(RequestMapping.class);
        assertNotNull(mapping);
        assertArrayEquals(new String[]{"/bi/admin/mmt/home"}, mapping.value());
        RoleLimit limit = MmtHomeController.class.getAnnotation(RoleLimit.class);
        assertNotNull(limit);
        assertArrayEquals(new AccountEnum.Client[]{AccountEnum.Client.MMT_CHANNEL}, limit.client());
        Set<String> mmtPaths = Arrays.stream(MmtHomeController.class.getDeclaredMethods())
                .filter(m -> m.getName().startsWith("mmtHome"))
                .map(m -> m.getAnnotation(PostMapping.class))
                .filter(Objects::nonNull)
                .flatMap(m -> Arrays.stream(m.value()))
                .collect(Collectors.toSet());
        assertEquals(Set.of("/overview", "/month-trend", "/goods-top5", "/store-top5", "/todo"), mmtPaths);
        for (Method method : MmtHomeController.class.getDeclaredMethods()) {
            if (method.getName().startsWith("mmtHome")) {
                assertNull(method.getAnnotation(RoleLimit.class));
            }
        }
        Set<String> adminPaths = Arrays.stream(AdminController.class.getDeclaredMethods())
                .map(m -> m.getAnnotation(PostMapping.class))
                .filter(Objects::nonNull)
                .flatMap(m -> Arrays.stream(m.value()))
                .collect(Collectors.toSet());
        assertTrue(adminPaths.contains("/home/overview"));
        assertTrue(adminPaths.contains("/home/trend"));
        assertTrue(adminPaths.contains("/home/month-summary"));
        assertFalse(adminPaths.stream().anyMatch(path -> path.contains("mmt/home")));
        assertArrayEquals(new AccountEnum.Client[]{AccountEnum.Client.ADMIN},
                AdminController.class.getAnnotation(RoleLimit.class).client());
    }

    @Test
    void delegatesTodoToService() {
        MmtHomeService service = mock(MmtHomeService.class);
        MmtHomeTodoRes expected = new MmtHomeTodoRes();
        when(service.todo()).thenReturn(expected);
        PlatformResult<MmtHomeTodoRes> result = new MmtHomeController(service).mmtHomeTodo();
        assertTrue(result.isSuccess());
        assertSame(expected, result.getData());
        verify(service).todo();
    }

    @Test
    void delegatesOverviewToService() {
        MmtHomeService service = mock(MmtHomeService.class);
        MmtHomePeriodReq req = new MmtHomePeriodReq();
        MmtHomeOverviewRes expected = new MmtHomeOverviewRes();
        when(service.overview(req)).thenReturn(expected);
        MmtHomeController controller = new MmtHomeController(service);
        PlatformResult<MmtHomeOverviewRes> result = controller.mmtHomeOverview(req);
        assertTrue(result.isSuccess());
        assertSame(expected, result.getData());
        verify(service).overview(req);
    }

    @Test
    void serviceServesOverviewWithoutEntryOrClientRestriction() {
        MmtHomeServiceImpl service = service();
        MmtHomeOverviewRes expected = new MmtHomeOverviewRes();
        when(statDomain.overview(any())).thenReturn(expected);
        try (MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
            cache.when(() -> BiCache.getOrSet(anyString(), anyLong(), any()))
                    .thenAnswer(invocation -> ((Supplier<?>) invocation.getArgument(2)).get());
            assertSame(expected, service.overview(new MmtHomePeriodReq()));
        }
    }

    @Test
    void storeTop5UsesCurrentAccountWithoutCheckingClient() {
        MmtHomeServiceImpl service = service();
        List<MmtStoreRankRes> expected = List.of(new MmtStoreRankRes());
        when(rankDomain.storeTop5(any(), eq(7L))).thenReturn(expected);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
             MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(7L);
            cache.when(() -> BiCache.getOrSet(anyString(), anyLong(), any()))
                    .thenAnswer(invocation -> ((Supplier<?>) invocation.getArgument(2)).get());
            assertSame(expected, service.storeTop5(new MmtHomePeriodReq()));
            verify(rankDomain).storeTop5(any(), eq(7L));
        }
    }

    @Test
    void rejectsUnknownScopeParametersWithParamError() throws Exception {
        MmtHomePeriodReq req = new ObjectMapper().readValue(
                "{\"period\":\"TODAY\",\"storeId\":9,\"supplierId\":3}", MmtHomePeriodReq.class);
        MmtHomeServiceImpl service = service();
        BusinessException error = assertThrows(BusinessException.class, () -> service.overview(req));
        assertEquals(BaseErrorCode.PARAM.getCode(), error.getCode());
        verifyNoInteractions(statDomain, monthTrendDomain, rankDomain);
    }

    private MmtHomeServiceImpl service() {
        return new MmtHomeServiceImpl(statDomain, monthTrendDomain, rankDomain, todoDomain);
    }
}
