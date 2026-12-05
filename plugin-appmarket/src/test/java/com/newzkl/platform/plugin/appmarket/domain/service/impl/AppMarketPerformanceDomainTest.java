package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketAccountApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketStoreApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketPerformanceRepository;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketPerformanceDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketPerformanceSummaryDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketPerformanceAccountQuery;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketPerformanceSummaryQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 业绩归属与资格快照测试
 *
 * <p>覆盖个人 / 直推两行业绩、支付时点门店资格、其他开通路径、重复事件与零金额边界</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("业绩归属与资格快照")
class AppMarketPerformanceDomainTest {

    private static final Long ORDER_ID = 8001L;
    private static final Long APP_ID = 400L;
    private static final Long BUYER_ID = 1001L;
    private static final Long PARENT_ID = 2001L;
    private static final String ORDER_NO = "NO8001";
    private static final LocalDateTime PAY_TIME = LocalDateTime.of(2026, 12, 5, 10, 0);

    @Mock
    private AppMarketPerformanceRepository appMarketPerformanceRepository;
    @Mock
    private AppMarketStoreApi appMarketStoreApi;
    @Mock
    private AppMarketAccountApi appMarketAccountApi;

    @InjectMocks
    private AppMarketPerformanceDomainImpl appMarketPerformanceDomain;

    @Test
    @DisplayName("下单人与直接上级均为店主: 写个人与直推两行")
    void bothStoreOwners_writesPersonalAndDirect() {
        when(appMarketStoreApi.storeExists(BUYER_ID)).thenReturn(true);
        when(appMarketStoreApi.storeExists(PARENT_ID)).thenReturn(true);
        when(appMarketAccountApi.inviteChain(BUYER_ID, 1)).thenReturn(List.of(PARENT_ID));

        appMarketPerformanceDomain.recordPayment(order(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, "100"));

        ArgumentCaptor<AppMarketPerformanceDTO> captor = ArgumentCaptor.forClass(AppMarketPerformanceDTO.class);
        verify(appMarketPerformanceRepository, times(2)).save(captor.capture());
        AppMarketPerformanceDTO personal = row(captor.getAllValues(), AppMarketEnum.PerformanceType.PERSONAL);
        AppMarketPerformanceDTO direct = row(captor.getAllValues(), AppMarketEnum.PerformanceType.DIRECT);
        assertRow(personal, AppMarketEnum.PerformanceType.PERSONAL, BUYER_ID);
        assertRow(direct, AppMarketEnum.PerformanceType.DIRECT, PARENT_ID);
    }

    @Test
    @DisplayName("下单人非店主、上级为店主: 只写直推")
    void buyerNotOwner_writesDirectOnly() {
        when(appMarketStoreApi.storeExists(BUYER_ID)).thenReturn(false);
        when(appMarketStoreApi.storeExists(PARENT_ID)).thenReturn(true);
        when(appMarketAccountApi.inviteChain(BUYER_ID, 1)).thenReturn(List.of(PARENT_ID));

        appMarketPerformanceDomain.recordPayment(order(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, "100"));

        ArgumentCaptor<AppMarketPerformanceDTO> captor = ArgumentCaptor.forClass(AppMarketPerformanceDTO.class);
        verify(appMarketPerformanceRepository, times(1)).save(captor.capture());
        assertRow(captor.getValue(), AppMarketEnum.PerformanceType.DIRECT, PARENT_ID);
    }

    @Test
    @DisplayName("上级非店主: 只写个人")
    void parentNotOwner_writesPersonalOnly() {
        when(appMarketStoreApi.storeExists(BUYER_ID)).thenReturn(true);
        when(appMarketStoreApi.storeExists(PARENT_ID)).thenReturn(false);
        when(appMarketAccountApi.inviteChain(BUYER_ID, 1)).thenReturn(List.of(PARENT_ID));

        appMarketPerformanceDomain.recordPayment(order(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, "100"));

        ArgumentCaptor<AppMarketPerformanceDTO> captor = ArgumentCaptor.forClass(AppMarketPerformanceDTO.class);
        verify(appMarketPerformanceRepository, times(1)).save(captor.capture());
        assertRow(captor.getValue(), AppMarketEnum.PerformanceType.PERSONAL, BUYER_ID);
    }

    @Test
    @DisplayName("邀请链缺失: 只写个人")
    void parentMissing_writesPersonalOnly() {
        when(appMarketStoreApi.storeExists(BUYER_ID)).thenReturn(true);
        when(appMarketAccountApi.inviteChain(BUYER_ID, 1)).thenReturn(List.of());

        appMarketPerformanceDomain.recordPayment(order(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, "100"));

        ArgumentCaptor<AppMarketPerformanceDTO> captor = ArgumentCaptor.forClass(AppMarketPerformanceDTO.class);
        verify(appMarketPerformanceRepository, times(1)).save(captor.capture());
        assertRow(captor.getValue(), AppMarketEnum.PerformanceType.PERSONAL, BUYER_ID);
        verify(appMarketStoreApi, never()).storeExists(PARENT_ID);
    }

    @Test
    @DisplayName("门店经其他路径开通: 按门店域判定写个人业绩")
    void otherOpenPath_writesPersonalByStoreDomain() {
        when(appMarketStoreApi.storeExists(BUYER_ID)).thenReturn(true);
        when(appMarketAccountApi.inviteChain(BUYER_ID, 1)).thenReturn(List.of());

        appMarketPerformanceDomain.recordPayment(order(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, "100"));

        ArgumentCaptor<AppMarketPerformanceDTO> captor = ArgumentCaptor.forClass(AppMarketPerformanceDTO.class);
        verify(appMarketPerformanceRepository, times(1)).save(captor.capture());
        assertRow(captor.getValue(), AppMarketEnum.PerformanceType.PERSONAL, BUYER_ID);
    }

    @Test
    @DisplayName("下单人与上级均非店主: 不写业绩")
    void neitherStoreOwner_writesNothing() {
        when(appMarketStoreApi.storeExists(BUYER_ID)).thenReturn(false);
        when(appMarketStoreApi.storeExists(PARENT_ID)).thenReturn(false);
        when(appMarketAccountApi.inviteChain(BUYER_ID, 1)).thenReturn(List.of(PARENT_ID));

        appMarketPerformanceDomain.recordPayment(order(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, "100"));

        verify(appMarketPerformanceRepository, never()).save(any());
    }

    @Test
    @DisplayName("支付事件重复投递: 已存在行跳过")
    void duplicateEvent_skipsExistingRows() {
        when(appMarketStoreApi.storeExists(BUYER_ID)).thenReturn(true);
        when(appMarketStoreApi.storeExists(PARENT_ID)).thenReturn(true);
        when(appMarketAccountApi.inviteChain(BUYER_ID, 1)).thenReturn(List.of(PARENT_ID));
        when(appMarketPerformanceRepository.exists(anyString(), anyLong(), any(), anyLong(), any()))
                .thenReturn(true);

        appMarketPerformanceDomain.recordPayment(order(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, "100"));

        verify(appMarketPerformanceRepository, never()).save(any());
    }

    @Test
    @DisplayName("首次写账部分失败后重投: 只补缺失行")
    void partialExisting_fillsMissingRow() {
        when(appMarketStoreApi.storeExists(BUYER_ID)).thenReturn(true);
        when(appMarketStoreApi.storeExists(PARENT_ID)).thenReturn(true);
        when(appMarketAccountApi.inviteChain(BUYER_ID, 1)).thenReturn(List.of(PARENT_ID));
        when(appMarketPerformanceRepository.exists(anyString(), anyLong(), any(), anyLong(), any()))
                .thenAnswer(invocation -> invocation.getArgument(2) == AppMarketEnum.PerformanceType.PERSONAL);

        appMarketPerformanceDomain.recordPayment(order(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, "100"));

        ArgumentCaptor<AppMarketPerformanceDTO> captor = ArgumentCaptor.forClass(AppMarketPerformanceDTO.class);
        verify(appMarketPerformanceRepository, times(1)).save(captor.capture());
        assertRow(captor.getValue(), AppMarketEnum.PerformanceType.DIRECT, PARENT_ID);
    }

    @Test
    @DisplayName("零金额订单: 不写业绩")
    void zeroAmount_writesNothing() {
        appMarketPerformanceDomain.recordPayment(order(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, "0"));

        verifyNoInteractions(appMarketPerformanceRepository, appMarketStoreApi, appMarketAccountApi);
    }

    @Test
    @DisplayName("合伙人应用: 不写业绩账")
    void partnerApp_writesNothing() {
        appMarketPerformanceDomain.recordPayment(order(AppMarketEnum.AppType.PARTNER_ORDER, "100"));

        verifyNoInteractions(appMarketPerformanceRepository, appMarketStoreApi, appMarketAccountApi);
    }

    @Test
    @DisplayName("账户业绩明细: 账号缺失返回参数错误")
    void pageAccount_missingAccount_throwsParamError() {
        AppMarketPerformanceAccountQuery query = new AppMarketPerformanceAccountQuery();

        assertThrows(BusinessException.class, () -> appMarketPerformanceDomain.pageAccount(query));
    }

    @Test
    @DisplayName("账户业绩明细: 按账号委派仓储查询")
    void pageAccount_delegatesRepository() {
        AppMarketPerformanceAccountQuery query = new AppMarketPerformanceAccountQuery();
        query.setAccountId(BUYER_ID);
        Page<AppMarketPerformanceDTO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(new AppMarketPerformanceDTO()));
        when(appMarketPerformanceRepository.pageAccount(query)).thenReturn(page);

        Page<AppMarketPerformanceDTO> result = appMarketPerformanceDomain.pageAccount(query);

        assertEquals(1, result.getRecords().size());
        verify(appMarketPerformanceRepository).pageAccount(query);
    }

    @Test
    @DisplayName("全员业绩汇总: 委派仓储分组查询")
    void summaryPage_delegatesRepository() {
        AppMarketPerformanceSummaryQuery query = new AppMarketPerformanceSummaryQuery();
        query.setAppType(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE);
        query.setBillMonth("2026-12");
        Page<AppMarketPerformanceSummaryDTO> page = new Page<>(1, 10, 1);
        AppMarketPerformanceSummaryDTO summary = new AppMarketPerformanceSummaryDTO();
        summary.setAccountId(BUYER_ID);
        page.setRecords(List.of(summary));
        when(appMarketPerformanceRepository.summaryPage(query)).thenReturn(page);

        Page<AppMarketPerformanceSummaryDTO> result = appMarketPerformanceDomain.summaryPage(query);

        assertEquals(1, result.getTotal());
        assertEquals(BUYER_ID, result.getRecords().get(0).getAccountId());
        verify(appMarketPerformanceRepository).summaryPage(query);
    }

    private AppMarketAppOrderDTO order(AppMarketEnum.AppType appType, String amount) {
        AppMarketAppOrderDTO appOrder = new AppMarketAppOrderDTO();
        appOrder.setOrderId(ORDER_ID);
        appOrder.setOrderNo(ORDER_NO);
        appOrder.setAppId(APP_ID);
        appOrder.setAppType(appType);
        appOrder.setAccountId(BUYER_ID);
        appOrder.setGoodsAmount(Money.of(amount));
        appOrder.setPayTime(PAY_TIME);
        return appOrder;
    }

    private AppMarketPerformanceDTO row(List<AppMarketPerformanceDTO> rows, AppMarketEnum.PerformanceType perfType) {
        return rows.stream().filter(row -> row.getPerfType() == perfType).findFirst().orElseThrow();
    }

    private void assertRow(AppMarketPerformanceDTO row, AppMarketEnum.PerformanceType perfType, Long benefitAccountId) {
        assertEquals(String.valueOf(ORDER_ID), row.getEventId());
        assertEquals(ORDER_ID, row.getOrderId());
        assertEquals(ORDER_NO, row.getOrderNo());
        assertEquals(APP_ID, row.getAppId());
        assertEquals(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, row.getAppType());
        assertEquals(AppMarketEnum.PerformanceSource.ORDER_PAYMENT, row.getSource());
        assertEquals(perfType, row.getPerfType());
        assertEquals(BUYER_ID, row.getBuyerAccountId());
        assertEquals(benefitAccountId, row.getBenefitAccountId());
        assertEquals(Long.valueOf(10000L), row.getAmount().getCent());
        assertEquals(PAY_TIME, row.getPayTime());
        assertEquals("2026-12", row.getBillMonth());
        assertNull(row.getReversalOfId());
    }
}
