package com.newzkl.platform.plugin.bi.application.service.impl;

import com.newzkl.platform.plugin.bi.action.config.BiProperties;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeMonthTrendDomain;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeRankDomain;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeStatDomain;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeTodoDomain;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeTodoRes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MmtHomeTodoServiceTest {

    @Mock
    private MmtHomeStatDomain statDomain;

    @Mock
    private MmtHomeMonthTrendDomain monthTrendDomain;

    @Mock
    private MmtHomeRankDomain rankDomain;

    @Mock
    private MmtHomeTodoDomain todoDomain;

    @Test
    void cachesTodoByBusinessDateAndDelegatesToDomain() {
        MmtHomeTodoRes expected = new MmtHomeTodoRes();
        expected.setWaitDeliveryCount(2);
        when(todoDomain.todo(any(LocalDateTime.class))).thenReturn(expected);
        MmtHomeServiceImpl service = new MmtHomeServiceImpl(statDomain, monthTrendDomain, rankDomain, todoDomain);
        String businessDate = LocalDate.now().toString();
        try (MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
            cache.when(() -> BiCache.getOrSet(anyString(), anyLong(), any()))
                    .thenAnswer(invocation -> ((Supplier<?>) invocation.getArgument(2)).get());

            assertSame(expected, service.todo());

            cache.verify(() -> BiCache.getOrSet(eq("bi:mmt:home:v1:todo:" + businessDate),
                    eq(BiProperties.todoCacheTtl), any()));
        }
        ArgumentCaptor<LocalDateTime> nowCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(todoDomain).todo(nowCaptor.capture());
        assertNotNull(nowCaptor.getValue());
        assertEquals(businessDate, nowCaptor.getValue().toLocalDate().toString());
    }

    @Test
    void returnsCachedTodoWithoutCallingDomain() {
        MmtHomeTodoRes cached = new MmtHomeTodoRes();
        cached.setSoldOutCount(4);
        MmtHomeServiceImpl service = new MmtHomeServiceImpl(statDomain, monthTrendDomain, rankDomain, todoDomain);
        String businessDate = LocalDate.now().toString();
        try (MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
            cache.when(() -> BiCache.getOrSet(anyString(), anyLong(), any())).thenReturn(cached);

            assertSame(cached, service.todo());

            cache.verify(() -> BiCache.getOrSet(eq("bi:mmt:home:v1:todo:" + businessDate),
                    eq(BiProperties.todoCacheTtl), any()));
        }
        verifyNoInteractions(todoDomain);
    }
}
