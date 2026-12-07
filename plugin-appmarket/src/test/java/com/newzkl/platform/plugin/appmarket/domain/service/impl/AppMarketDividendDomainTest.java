package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.cci.service.CciIncomeDomain;
import com.newzkl.platform.base.biz.finance.model.cci.res.CciIncomeConvertRes;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketAccountApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketPurseApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppOrderRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketDividendBillRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketDividendUserBillRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketPerformanceRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketIdentityDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketTypeConfigDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAccountBriefDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketBaseConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketDividendBillDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketDividendUserBillDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketPerformanceSummaryDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketDividendBillQuery;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketDividendUserBillQuery;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketDividendUserBillRes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 月度分红账单生成测试
 *
 * <p>覆盖平均 / 加权公式、零值边界、配置快照与重建守卫</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("月度分红账单生成")
class AppMarketDividendDomainTest {

    private static final String BILL_MONTH = "2026-11";
    private static final LocalDateTime START = LocalDateTime.of(2026, 11, 1, 0, 0);
    private static final LocalDateTime END = LocalDateTime.of(2026, 12, 1, 0, 0);
    private static final Long BILL_ID = 10L;

    @Mock
    private AppMarketTypeConfigDomain appMarketTypeConfigDomain;
    @Mock
    private AppMarketIdentityDomain appMarketIdentityDomain;
    @Mock
    private AppMarketPerformanceRepository appMarketPerformanceRepository;
    @Mock
    private AppMarketAppOrderRepository appMarketAppOrderRepository;
    @Mock
    private AppMarketDividendBillRepository appMarketDividendBillRepository;
    @Mock
    private AppMarketDividendUserBillRepository appMarketDividendUserBillRepository;
    @Mock
    private CciIncomeDomain cciIncomeDomain;
    @Mock
    private AppMarketPurseApi appMarketPurseApi;
    @Mock
    private AppMarketAccountApi appMarketAccountApi;

    @InjectMocks
    private AppMarketDividendDomainImpl appMarketDividendDomain;

    @Test
    @DisplayName("合伙人平均分红: 快照账单并按最大余额法平分")
    void generate_partnerAverage_snapshotsBillAndSplitsPool() {
        when(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.PARTNER_ORDER))
                .thenReturn(config("5", AppMarketEnum.DividendCondition.PARTNER));
        when(appMarketIdentityDomain.holderAccounts(AppMarketEnum.RightsType.PARTNER_IDENTITY, END))
                .thenReturn(List.of(101L, 102L, 103L));
        when(appMarketAppOrderRepository.sumGoodsAmount(AppMarketEnum.AppType.PARTNER_ORDER, START, END))
                .thenReturn(Money.of("10000"));
        when(appMarketAppOrderRepository.countOrders(AppMarketEnum.AppType.PARTNER_ORDER, START, END))
                .thenReturn(2);
        when(appMarketAppOrderRepository.listSpuIds(AppMarketEnum.AppType.PARTNER_ORDER, START, END))
                .thenReturn(List.of(9101L, 9102L, 9103L));
        when(appMarketDividendBillRepository.save(any())).thenReturn(BILL_ID);

        appMarketDividendDomain.generate(AppMarketEnum.AppType.PARTNER_ORDER, BILL_MONTH);

        AppMarketDividendBillDTO bill = capturedBill();
        assertEquals(AppMarketEnum.AppType.PARTNER_ORDER, bill.getAppType());
        assertEquals(BILL_MONTH, bill.getBillMonth());
        assertEquals(0, bill.getDividendRatio().compareTo(new BigDecimal("5")));
        assertEquals(AppMarketEnum.DividendCondition.PARTNER, bill.getDividendCondition());
        assertEquals("生态共建回馈激励", bill.getDividendAwardName());
        assertEquals(Long.valueOf(1000000L), bill.getProjectRevenue().getCent());
        assertEquals(Long.valueOf(50000L), bill.getPreSettleDividend().getCent());
        assertEquals(Long.valueOf(0L), bill.getTotalSalesAmount().getCent());
        assertEquals(2, bill.getSettleOrderCount());
        assertEquals(3, bill.getSettleGoodsCount());
        assertEquals(3, bill.getParticipantCount());
        assertEquals(AppMarketEnum.DividendBillState.PRE_SETTLED, bill.getState());

        List<AppMarketDividendUserBillDTO> rows = capturedUserRows();
        assertEquals(3, rows.size());
        List<Long> amounts = rows.stream().map(row -> row.getPreSettleAmount().getCent())
                .sorted(Comparator.naturalOrder()).toList();
        assertEquals(List.of(16666L, 16667L, 16667L), amounts);
        assertEquals(Long.valueOf(50000L), rows.stream().mapToLong(row -> row.getPreSettleAmount().getCent()).sum());
        assertEquals("AMD1-2026-11-101",
                rows.stream().filter(row -> row.getAccountId() == 101L).findFirst().orElseThrow().getRecordNo());
        assertEquals(AppMarketEnum.PlanStatus.PENDING_ISSUE, rows.get(0).getStatus());
        assertNotNull(rows.get(0).getShareRatio());
        verify(appMarketIdentityDomain).holderAccounts(AppMarketEnum.RightsType.PARTNER_IDENTITY, END);
    }

    @Test
    @DisplayName("类型未配置分红: 不生成账单")
    void generate_noConfig_skips() {
        when(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.PARTNER_ORDER)).thenReturn(null);

        appMarketDividendDomain.generate(AppMarketEnum.AppType.PARTNER_ORDER, BILL_MONTH);

        verify(appMarketDividendBillRepository, never()).save(any());
        verify(appMarketDividendBillRepository, never()).update(any());
    }

    @Test
    @DisplayName("分红比例为 0: 不生成账单")
    void generate_zeroRatio_skips() {
        when(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.PARTNER_ORDER))
                .thenReturn(config("0", null));

        appMarketDividendDomain.generate(AppMarketEnum.AppType.PARTNER_ORDER, BILL_MONTH);

        verify(appMarketDividendBillRepository, never()).save(any());
    }

    @Test
    @DisplayName("无合伙人: 生成零金额账单且不生成人员明细")
    void generate_noPartners_zeroBill() {
        when(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.PARTNER_ORDER))
                .thenReturn(config("5", AppMarketEnum.DividendCondition.PARTNER));
        when(appMarketIdentityDomain.holderAccounts(AppMarketEnum.RightsType.PARTNER_IDENTITY, END))
                .thenReturn(List.of());
        when(appMarketAppOrderRepository.sumGoodsAmount(AppMarketEnum.AppType.PARTNER_ORDER, START, END))
                .thenReturn(Money.of("10000"));
        when(appMarketDividendBillRepository.save(any())).thenReturn(BILL_ID);

        appMarketDividendDomain.generate(AppMarketEnum.AppType.PARTNER_ORDER, BILL_MONTH);

        AppMarketDividendBillDTO bill = capturedBill();
        assertEquals(Long.valueOf(0L), bill.getPreSettleDividend().getCent());
        assertEquals(0, bill.getParticipantCount());
        verify(appMarketDividendUserBillRepository, never()).saveBatch(any());
    }

    @Test
    @DisplayName("零营收: 有合伙人时照常生成人员明细, 金额为 0 且保留占比")
    void generate_zeroRevenue_keepsParticipantSnapshot() {
        when(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.PARTNER_ORDER))
                .thenReturn(config("5", AppMarketEnum.DividendCondition.PARTNER));
        when(appMarketIdentityDomain.holderAccounts(AppMarketEnum.RightsType.PARTNER_IDENTITY, END))
                .thenReturn(List.of(101L, 102L));
        when(appMarketAppOrderRepository.sumGoodsAmount(AppMarketEnum.AppType.PARTNER_ORDER, START, END))
                .thenReturn(Money.ZERO);
        when(appMarketDividendBillRepository.save(any())).thenReturn(BILL_ID);

        appMarketDividendDomain.generate(AppMarketEnum.AppType.PARTNER_ORDER, BILL_MONTH);

        AppMarketDividendBillDTO bill = capturedBill();
        assertEquals(Long.valueOf(0L), bill.getPreSettleDividend().getCent());
        assertEquals(2, bill.getParticipantCount());
        List<AppMarketDividendUserBillDTO> rows = capturedUserRows();
        assertEquals(2, rows.size());
        assertEquals(Long.valueOf(0L),
                rows.stream().mapToLong(row -> row.getPreSettleAmount().getCent()).sum());
        assertEquals(0, rows.get(0).getShareRatio().compareTo(new BigDecimal("0.50000000")));
    }

    @Test
    @DisplayName("店主加权分红: 按团队业绩占比分池")
    void generate_weighted_splitsByTeamPerformance() {
        when(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE))
                .thenReturn(config("5", AppMarketEnum.DividendCondition.STORE_OWNER));
        when(appMarketAppOrderRepository.sumGoodsAmount(
                AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, START, END)).thenReturn(Money.of("10000"));
        when(appMarketAppOrderRepository.countOrders(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, START, END))
                .thenReturn(2);
        when(appMarketAppOrderRepository.listSpuIds(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, START, END))
                .thenReturn(List.of(9101L, 9102L));
        when(appMarketPerformanceRepository.summarize(
                AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, BILL_MONTH))
                .thenReturn(List.of(summary(201L, "6000", "0"), summary(202L, "0", "4000")));
        when(appMarketDividendBillRepository.save(any())).thenReturn(BILL_ID);

        appMarketDividendDomain.generate(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, BILL_MONTH);

        AppMarketDividendBillDTO bill = capturedBill();
        assertEquals(Long.valueOf(50000L), bill.getPreSettleDividend().getCent());
        assertEquals(Long.valueOf(1000000L), bill.getTotalSalesAmount().getCent());
        assertEquals(2, bill.getSettleOrderCount());
        assertEquals(2, bill.getSettleGoodsCount());
        assertEquals(2, bill.getParticipantCount());
        List<AppMarketDividendUserBillDTO> rows = capturedUserRows();
        AppMarketDividendUserBillDTO first = rows.stream().filter(row -> row.getAccountId() == 201L)
                .findFirst().orElseThrow();
        AppMarketDividendUserBillDTO second = rows.stream().filter(row -> row.getAccountId() == 202L)
                .findFirst().orElseThrow();
        assertEquals(Long.valueOf(30000L), first.getPreSettleAmount().getCent());
        assertEquals(Long.valueOf(20000L), second.getPreSettleAmount().getCent());
        assertEquals(0, first.getShareRatio().compareTo(new BigDecimal("0.60000000")));
        assertEquals(0, second.getShareRatio().compareTo(new BigDecimal("0.40000000")));
        assertEquals(Long.valueOf(600000L), first.getTeamAmount().getCent());
    }

    @Test
    @DisplayName("月总销售业绩为 0: 零金额账单且无人员明细")
    void generate_weightedZeroSales_zeroBill() {
        when(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE))
                .thenReturn(config("5", AppMarketEnum.DividendCondition.STORE_OWNER));
        when(appMarketAppOrderRepository.sumGoodsAmount(
                AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, START, END)).thenReturn(Money.of("10000"));
        when(appMarketPerformanceRepository.summarize(
                AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, BILL_MONTH)).thenReturn(List.of());
        when(appMarketDividendBillRepository.save(any())).thenReturn(BILL_ID);

        appMarketDividendDomain.generate(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, BILL_MONTH);

        AppMarketDividendBillDTO bill = capturedBill();
        assertEquals(Long.valueOf(0L), bill.getPreSettleDividend().getCent());
        assertEquals(Long.valueOf(0L), bill.getTotalSalesAmount().getCent());
        assertEquals(0, bill.getParticipantCount());
        verify(appMarketDividendUserBillRepository, never()).saveBatch(any());
    }

    @Test
    @DisplayName("零营收: 有店主参与人时照常生成人员明细并保留业绩占比")
    void generate_weightedZeroRevenue_keepsParticipantSnapshot() {
        when(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE))
                .thenReturn(config("5", AppMarketEnum.DividendCondition.STORE_OWNER));
        when(appMarketAppOrderRepository.sumGoodsAmount(
                AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, START, END)).thenReturn(Money.ZERO);
        when(appMarketPerformanceRepository.summarize(
                AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, BILL_MONTH))
                .thenReturn(List.of(summary(201L, "6000", "0"), summary(202L, "0", "4000")));
        when(appMarketDividendBillRepository.save(any())).thenReturn(BILL_ID);

        appMarketDividendDomain.generate(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, BILL_MONTH);

        AppMarketDividendBillDTO bill = capturedBill();
        assertEquals(Long.valueOf(0L), bill.getPreSettleDividend().getCent());
        assertEquals(2, bill.getParticipantCount());
        List<AppMarketDividendUserBillDTO> rows = capturedUserRows();
        assertEquals(2, rows.size());
        assertEquals(0, rows.stream().filter(row -> row.getAccountId() == 201L).findFirst().orElseThrow()
                .getShareRatio().compareTo(new BigDecimal("0.60000000")));
        assertEquals(Long.valueOf(0L),
                rows.stream().mapToLong(row -> row.getPreSettleAmount().getCent()).sum());
    }

    @Test
    @DisplayName("预结算账单重复生成: 更新账单并重建人员明细")
    void generate_existingPreSettled_rebuilds() {
        AppMarketDividendBillDTO existing = new AppMarketDividendBillDTO();
        existing.setId(BILL_ID);
        existing.setState(AppMarketEnum.DividendBillState.PRE_SETTLED);
        when(appMarketDividendBillRepository.byAppTypeAndMonth(AppMarketEnum.AppType.PARTNER_ORDER, BILL_MONTH))
                .thenReturn(existing);
        when(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.PARTNER_ORDER))
                .thenReturn(config("5", AppMarketEnum.DividendCondition.PARTNER));
        when(appMarketIdentityDomain.holderAccounts(AppMarketEnum.RightsType.PARTNER_IDENTITY, END))
                .thenReturn(List.of(101L));
        when(appMarketAppOrderRepository.sumGoodsAmount(AppMarketEnum.AppType.PARTNER_ORDER, START, END))
                .thenReturn(Money.of("10000"));
        when(appMarketAppOrderRepository.countOrders(AppMarketEnum.AppType.PARTNER_ORDER, START, END))
                .thenReturn(1);
        when(appMarketAppOrderRepository.listSpuIds(AppMarketEnum.AppType.PARTNER_ORDER, START, END))
                .thenReturn(List.of(9101L));

        appMarketDividendDomain.generate(AppMarketEnum.AppType.PARTNER_ORDER, BILL_MONTH);

        verify(appMarketDividendBillRepository, never()).save(any());
        ArgumentCaptor<AppMarketDividendBillDTO> billCaptor = ArgumentCaptor.forClass(AppMarketDividendBillDTO.class);
        verify(appMarketDividendBillRepository).update(billCaptor.capture());
        assertEquals(1, billCaptor.getValue().getSettleOrderCount());
        assertEquals(1, billCaptor.getValue().getSettleGoodsCount());
        verify(appMarketDividendUserBillRepository).deleteByBillId(BILL_ID);
        verify(appMarketDividendUserBillRepository).saveBatch(any());
    }

    @Test
    @DisplayName("已结算账单重复生成: 整单跳过")
    void generate_settled_skips() {
        AppMarketDividendBillDTO existing = new AppMarketDividendBillDTO();
        existing.setId(BILL_ID);
        existing.setState(AppMarketEnum.DividendBillState.SETTLED);
        when(appMarketDividendBillRepository.byAppTypeAndMonth(AppMarketEnum.AppType.PARTNER_ORDER, BILL_MONTH))
                .thenReturn(existing);

        appMarketDividendDomain.generate(AppMarketEnum.AppType.PARTNER_ORDER, BILL_MONTH);

        verifyNoInteractions(appMarketTypeConfigDomain, appMarketIdentityDomain, appMarketPerformanceRepository,
                appMarketAppOrderRepository, appMarketDividendUserBillRepository);
        verify(appMarketDividendBillRepository, never()).save(any());
        verify(appMarketDividendBillRepository, never()).update(any());
    }

    @Test
    @DisplayName("账单已发起结算: 重复生成跳过重建")
    void generate_settleInitiated_skipsRebuild() {
        AppMarketDividendBillDTO existing = new AppMarketDividendBillDTO();
        existing.setId(BILL_ID);
        existing.setState(AppMarketEnum.DividendBillState.PRE_SETTLED);
        existing.setSettleTime(LocalDateTime.of(2026, 12, 3, 10, 0));
        when(appMarketDividendBillRepository.byAppTypeAndMonth(AppMarketEnum.AppType.PARTNER_ORDER, BILL_MONTH))
                .thenReturn(existing);

        appMarketDividendDomain.generate(AppMarketEnum.AppType.PARTNER_ORDER, BILL_MONTH);

        verifyNoInteractions(appMarketTypeConfigDomain, appMarketIdentityDomain, appMarketPerformanceRepository,
                appMarketAppOrderRepository, appMarketDividendUserBillRepository);
        verify(appMarketDividendBillRepository, never()).save(any());
        verify(appMarketDividendBillRepository, never()).update(any());
    }

    @Test
    @DisplayName("结算携带调整营收: 按快照权重重算加权人员金额并落调整营收")
    void settle_adjustedRevenue_recomputesActualAmounts() {
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(bill(
                AppMarketEnum.DividendCondition.STORE_OWNER));
        AppMarketDividendUserBillDTO first = userRow(1L, 201L, "6000", "0");
        AppMarketDividendUserBillDTO second = userRow(2L, 202L, "0", "4000");
        when(appMarketDividendUserBillRepository.listByBillId(BILL_ID))
                .thenReturn(List.of(first, second))
                .thenReturn(List.of(issued(first), issued(second)));
        when(cciIncomeDomain.convert(any())).thenReturn(convertRes("10", "1.2"));
        when(appMarketDividendBillRepository.markSettled(any(), any(), any())).thenReturn(true);

        appMarketDividendDomain.settle(BILL_ID, Money.of("12000"));

        verifyNoInteractions(appMarketAppOrderRepository);
        ArgumentCaptor<Money> amounts = ArgumentCaptor.forClass(Money.class);
        verify(appMarketDividendUserBillRepository, times(2)).updateActualAmount(any(), amounts.capture());
        assertEquals(List.of(36000L, 24000L),
                amounts.getAllValues().stream().map(Money::getCent).toList());
        ArgumentCaptor<Money> revenue = ArgumentCaptor.forClass(Money.class);
        verify(appMarketDividendBillRepository).markSettleStart(eq(BILL_ID), revenue.capture(), any());
        assertEquals(Long.valueOf(1200000L), revenue.getValue().getCent());
        ArgumentCaptor<Money> pool = ArgumentCaptor.forClass(Money.class);
        verify(appMarketDividendBillRepository).markSettled(eq(BILL_ID), pool.capture(), any());
        assertEquals(Long.valueOf(60000L), pool.getValue().getCent());
    }

    @Test
    @DisplayName("结算携带调整营收: 合伙人按人数平分")
    void settle_adjustedRevenue_partnerSplitsEqually() {
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(bill(
                AppMarketEnum.DividendCondition.PARTNER));
        AppMarketDividendUserBillDTO first = userRow(1L, 101L, "0", "0");
        AppMarketDividendUserBillDTO second = userRow(2L, 102L, "0", "0");
        when(appMarketDividendUserBillRepository.listByBillId(BILL_ID))
                .thenReturn(List.of(first, second))
                .thenReturn(List.of(issued(first), issued(second)));
        when(cciIncomeDomain.convert(any())).thenReturn(convertRes("10", "1.2"));
        when(appMarketDividendBillRepository.markSettled(any(), any(), any())).thenReturn(true);

        appMarketDividendDomain.settle(BILL_ID, Money.of("10000"));

        ArgumentCaptor<Money> amounts = ArgumentCaptor.forClass(Money.class);
        verify(appMarketDividendUserBillRepository, times(2)).updateActualAmount(any(), amounts.capture());
        assertEquals(List.of(25000L, 25000L),
                amounts.getAllValues().stream().map(Money::getCent).toList());
    }

    @Test
    @DisplayName("结算调整营收为 0: 人员实际金额置零且不产生钱包入账")
    void settle_adjustedRevenueZero_setsActualZero() {
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(bill(
                AppMarketEnum.DividendCondition.STORE_OWNER));
        AppMarketDividendUserBillDTO first = userRow(1L, 201L, "6000", "0");
        AppMarketDividendUserBillDTO second = userRow(2L, 202L, "0", "4000");
        when(appMarketDividendUserBillRepository.listByBillId(BILL_ID))
                .thenReturn(List.of(first, second))
                .thenReturn(List.of(issued(first), issued(second)));
        when(appMarketDividendBillRepository.markSettled(any(), any(), any())).thenReturn(true);

        appMarketDividendDomain.settle(BILL_ID, Money.ZERO);

        ArgumentCaptor<Money> amounts = ArgumentCaptor.forClass(Money.class);
        verify(appMarketDividendUserBillRepository, times(2)).updateActualAmount(any(), amounts.capture());
        assertEquals(List.of(0L, 0L), amounts.getAllValues().stream().map(Money::getCent).toList());
        verifyNoInteractions(cciIncomeDomain, appMarketPurseApi);
    }

    @Test
    @DisplayName("结算传入负调整营收: 参数错误且不落库")
    void settle_negativeAdjustedRevenue_throws() {
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(bill(
                AppMarketEnum.DividendCondition.PARTNER));

        assertThrows(BusinessException.class, () -> appMarketDividendDomain.settle(BILL_ID, Money.of("-1")));

        verifyNoInteractions(appMarketDividendUserBillRepository, cciIncomeDomain, appMarketPurseApi);
        verify(appMarketDividendBillRepository, never()).markSettleStart(any(), any(), any());
    }

    @Test
    @DisplayName("账单已发起结算: 不可更改调整营收")
    void settle_changedRevenueAfterStart_throws() {
        AppMarketDividendBillDTO bill = bill(AppMarketEnum.DividendCondition.PARTNER);
        bill.setSettleTime(LocalDateTime.of(2026, 12, 3, 10, 0));
        bill.setAdjustedRevenue(Money.of("10000"));
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(bill);

        assertThrows(BusinessException.class, () -> appMarketDividendDomain.settle(BILL_ID, Money.of("12000")));

        verifyNoInteractions(appMarketDividendUserBillRepository, cciIncomeDomain, appMarketPurseApi);
        verify(appMarketDividendBillRepository, never()).markSettleStart(any(), any(), any());
    }

    @Test
    @DisplayName("账单已发起结算: 携带相同调整营收重试继续续发")
    void settle_resumeWithSameRevenue_proceeds() {
        AppMarketDividendBillDTO bill = bill(AppMarketEnum.DividendCondition.PARTNER);
        bill.setSettleTime(LocalDateTime.of(2026, 12, 3, 10, 0));
        bill.setAdjustedRevenue(Money.of("10000"));
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(bill);
        AppMarketDividendUserBillDTO first = userRow(1L, 101L, "0", "0");
        AppMarketDividendUserBillDTO second = userRow(2L, 102L, "0", "0");
        when(appMarketDividendUserBillRepository.listByBillId(BILL_ID))
                .thenReturn(List.of(first, second))
                .thenReturn(List.of(issued(first), issued(second)));
        when(cciIncomeDomain.convert(any())).thenReturn(convertRes("10", "1.2"));
        when(appMarketDividendBillRepository.markSettled(any(), any(), any())).thenReturn(true);

        appMarketDividendDomain.settle(BILL_ID, Money.of("10000"));

        ArgumentCaptor<Money> pool = ArgumentCaptor.forClass(Money.class);
        verify(appMarketDividendBillRepository).markSettled(eq(BILL_ID), pool.capture(), any());
        assertEquals(Long.valueOf(50000L), pool.getValue().getCent());
    }

    @Test
    @DisplayName("结算未传调整营收: 按已记录调整营收计算")
    void settle_persistedAdjustedRevenue_usedWhenAbsent() {
        AppMarketDividendBillDTO bill = bill(AppMarketEnum.DividendCondition.STORE_OWNER);
        bill.setAdjustedRevenue(Money.of("12000"));
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(bill);
        AppMarketDividendUserBillDTO first = userRow(1L, 201L, "6000", "0");
        AppMarketDividendUserBillDTO second = userRow(2L, 202L, "0", "4000");
        when(appMarketDividendUserBillRepository.listByBillId(BILL_ID))
                .thenReturn(List.of(first, second))
                .thenReturn(List.of(issued(first), issued(second)));
        when(cciIncomeDomain.convert(any())).thenReturn(convertRes("10", "1.2"));
        when(appMarketDividendBillRepository.markSettled(any(), any(), any())).thenReturn(true);

        appMarketDividendDomain.settle(BILL_ID, null);

        ArgumentCaptor<Money> pool = ArgumentCaptor.forClass(Money.class);
        verify(appMarketDividendBillRepository).markSettled(eq(BILL_ID), pool.capture(), any());
        assertEquals(Long.valueOf(60000L), pool.getValue().getCent());
        verify(appMarketDividendBillRepository).markSettleStart(eq(BILL_ID), isNull(), any());
    }

    @Test
    @DisplayName("账单不存在: 结算报错")
    void settle_missingBill_throws() {
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(null);

        assertThrows(BusinessException.class, () -> appMarketDividendDomain.settle(BILL_ID, Money.of("10000")));
    }

    @Test
    @DisplayName("分红池向下取整: 0.995 分不得进位为 1 分")
    void generate_poolFloor_boundaryDoesNotRoundUp() {
        when(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.PARTNER_ORDER))
                .thenReturn(config("99.5", AppMarketEnum.DividendCondition.PARTNER));
        when(appMarketIdentityDomain.holderAccounts(AppMarketEnum.RightsType.PARTNER_IDENTITY, END))
                .thenReturn(List.of(101L));
        when(appMarketAppOrderRepository.sumGoodsAmount(AppMarketEnum.AppType.PARTNER_ORDER, START, END))
                .thenReturn(Money.of("0.01"));
        when(appMarketDividendBillRepository.save(any())).thenReturn(BILL_ID);

        appMarketDividendDomain.generate(AppMarketEnum.AppType.PARTNER_ORDER, BILL_MONTH);

        AppMarketDividendBillDTO bill = capturedBill();
        assertEquals(Long.valueOf(0L), bill.getPreSettleDividend().getCent());
        assertEquals(1, bill.getParticipantCount());
        List<AppMarketDividendUserBillDTO> rows = capturedUserRows();
        assertEquals(1, rows.size());
        assertEquals(Long.valueOf(0L), rows.get(0).getPreSettleAmount().getCent());
    }

    @Test
    @DisplayName("结算调整营收分红池向下取整: 0.995 分不得进位")
    void settle_adjustedRevenue_poolFloor_boundaryDoesNotRoundUp() {
        AppMarketDividendBillDTO bill = bill(AppMarketEnum.DividendCondition.PARTNER);
        bill.setDividendRatio(new BigDecimal("99.5"));
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(bill);
        AppMarketDividendUserBillDTO row = userRow(1L, 101L, "0", "0");
        when(appMarketDividendUserBillRepository.listByBillId(BILL_ID))
                .thenReturn(List.of(row))
                .thenReturn(List.of(issued(row)));
        when(appMarketDividendBillRepository.markSettled(any(), any(), any())).thenReturn(true);

        appMarketDividendDomain.settle(BILL_ID, Money.of("0.01"));

        ArgumentCaptor<Money> amounts = ArgumentCaptor.forClass(Money.class);
        verify(appMarketDividendUserBillRepository).updateActualAmount(any(), amounts.capture());
        assertEquals(Long.valueOf(0L), amounts.getValue().getCent());
        verifyNoInteractions(cciIncomeDomain, appMarketPurseApi);
        ArgumentCaptor<Money> pool = ArgumentCaptor.forClass(Money.class);
        verify(appMarketDividendBillRepository).markSettled(eq(BILL_ID), pool.capture(), any());
        assertEquals(Long.valueOf(0L), pool.getValue().getCent());
    }

    @Test
    @DisplayName("结算分红池向下取整: 0.995 分不产生钱包入账")
    void settle_poolFloor_boundaryDoesNotIssue() {
        AppMarketDividendBillDTO bill = bill(AppMarketEnum.DividendCondition.PARTNER);
        bill.setDividendRatio(new BigDecimal("99.5"));
        bill.setProjectRevenue(Money.of("0.01"));
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(bill);
        AppMarketDividendUserBillDTO row = userRow(1L, 101L, "0", "0");
        when(appMarketDividendUserBillRepository.listByBillId(BILL_ID))
                .thenReturn(List.of(row))
                .thenReturn(List.of(issued(row)));
        when(appMarketDividendBillRepository.markSettled(any(), any(), any())).thenReturn(true);

        appMarketDividendDomain.settle(BILL_ID, null);

        verifyNoInteractions(cciIncomeDomain, appMarketPurseApi);
        ArgumentCaptor<Money> pool = ArgumentCaptor.forClass(Money.class);
        verify(appMarketDividendBillRepository).markSettled(eq(BILL_ID), pool.capture(), any());
        assertEquals(Long.valueOf(0L), pool.getValue().getCent());
    }

    @Test
    @DisplayName("账单分页: 委派仓储查询")
    void pageBills_delegates() {
        Page<AppMarketDividendBillDTO> page = new Page<>(1, 10, 1);
        when(appMarketDividendBillRepository.page(any())).thenReturn(page);

        assertEquals(1, appMarketDividendDomain.pageBills(new AppMarketDividendBillQuery()).getTotal());
    }

    @Test
    @DisplayName("人员明细分页: 账单不存在报错")
    void pageUsers_missingBill_throws() {
        AppMarketDividendUserBillQuery query = new AppMarketDividendUserBillQuery();
        query.setBillId(BILL_ID);
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(null);

        assertThrows(BusinessException.class, () -> appMarketDividendDomain.pageUsers(query));
        verifyNoInteractions(appMarketDividendUserBillRepository);
    }

    @Test
    @DisplayName("人员明细分页: 账单存在时委派查询")
    void pageUsers_delegates() {
        AppMarketDividendUserBillQuery query = new AppMarketDividendUserBillQuery();
        query.setBillId(BILL_ID);
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(bill(
                AppMarketEnum.DividendCondition.PARTNER));
        Page<AppMarketDividendUserBillDTO> page = new Page<>(1, 10, 1);
        when(appMarketDividendUserBillRepository.pageByBillId(query)).thenReturn(page);

        assertEquals(1, appMarketDividendDomain.pageUsers(query).getTotal());
    }

    @Test
    @DisplayName("人员明细分页: 按账号补齐昵称与头像")
    void pageUsers_enrichesNicknameAndHead() {
        AppMarketDividendUserBillQuery query = new AppMarketDividendUserBillQuery();
        query.setBillId(BILL_ID);
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(bill(
                AppMarketEnum.DividendCondition.PARTNER));
        Page<AppMarketDividendUserBillDTO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(userRow(1L, 101L, "0", "0")));
        when(appMarketDividendUserBillRepository.pageByBillId(query)).thenReturn(page);
        AppMarketAccountBriefDTO brief = new AppMarketAccountBriefDTO();
        brief.setNickname("张三");
        brief.setHead("https://img.example.com/a.png");
        when(appMarketAccountApi.accountBrief(101L, AccountEnum.Client.USER)).thenReturn(brief);

        Page<AppMarketDividendUserBillRes> res = appMarketDividendDomain.pageUsers(query);

        assertEquals(Long.valueOf(101L), res.getRecords().get(0).getAccountId());
        assertEquals("张三", res.getRecords().get(0).getNickname());
        assertEquals("https://img.example.com/a.png", res.getRecords().get(0).getHead());
    }

    @Test
    @DisplayName("人员明细分页: 账号缺失时昵称头像留空")
    void pageUsers_missingAccount_fieldsNull() {
        AppMarketDividendUserBillQuery query = new AppMarketDividendUserBillQuery();
        query.setBillId(BILL_ID);
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(bill(
                AppMarketEnum.DividendCondition.PARTNER));
        Page<AppMarketDividendUserBillDTO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(userRow(1L, 101L, "0", "0")));
        when(appMarketDividendUserBillRepository.pageByBillId(query)).thenReturn(page);
        when(appMarketAccountApi.accountBrief(101L, AccountEnum.Client.USER)).thenReturn(null);

        Page<AppMarketDividendUserBillRes> res = appMarketDividendDomain.pageUsers(query);

        assertNull(res.getRecords().get(0).getNickname());
        assertNull(res.getRecords().get(0).getHead());
    }

    @Test
    @DisplayName("人工结算: 逐人换算 CCI 入账并置已结算")
    void settle_issuesCciAndMarksSettled() {
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(bill(
                AppMarketEnum.DividendCondition.STORE_OWNER));
        AppMarketDividendUserBillDTO first = userRow(1L, 201L, "6000", "0");
        AppMarketDividendUserBillDTO second = userRow(2L, 202L, "0", "4000");
        when(appMarketDividendUserBillRepository.listByBillId(BILL_ID))
                .thenReturn(List.of(first, second))
                .thenReturn(List.of(issued(first), issued(second)));
        when(cciIncomeDomain.convert(any())).thenReturn(convertRes("10", "1.2"));
        when(appMarketDividendBillRepository.markSettled(any(), any(), any())).thenReturn(true);

        appMarketDividendDomain.settle(BILL_ID, null);

        verify(cciIncomeDomain, times(2)).convert(any());
        verify(appMarketPurseApi, times(2)).purseAdd(anyString(), anyLong(),
                eq(PurseEnum.Type.CCI_COIN), eq(PurseEnum.AlterType.APPMARKET_REWARD), any());
        verify(appMarketDividendUserBillRepository, times(2)).markIssued(any(), any());
        ArgumentCaptor<Money> pool = ArgumentCaptor.forClass(Money.class);
        verify(appMarketDividendBillRepository).markSettled(eq(BILL_ID), pool.capture(), any());
        assertEquals(Long.valueOf(50000L), pool.getValue().getCent());
    }

    @Test
    @DisplayName("结算: cci_quantity 为 DB NULL 哨兵时照常换算并入账")
    void settle_nullSentinelQuantity_convertsAndIssues() {
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(bill(
                AppMarketEnum.DividendCondition.STORE_OWNER));
        AppMarketDividendUserBillDTO row = userRow(1L, 201L, "6000", "0");
        row.setCciQuantity(Money.nullVal());
        when(appMarketDividendUserBillRepository.listByBillId(BILL_ID))
                .thenReturn(List.of(row))
                .thenReturn(List.of(issued(row)));
        when(cciIncomeDomain.convert(any())).thenReturn(convertRes("10", "1.2"));
        when(appMarketDividendBillRepository.markSettled(any(), any(), any())).thenReturn(true);

        appMarketDividendDomain.settle(BILL_ID, null);

        verify(cciIncomeDomain).convert(any());
        ArgumentCaptor<Money> quantity = ArgumentCaptor.forClass(Money.class);
        verify(appMarketPurseApi).purseAdd(eq(row.getRecordNo()), eq(201L),
                eq(PurseEnum.Type.CCI_COIN), eq(PurseEnum.AlterType.APPMARKET_REWARD), quantity.capture());
        assertEquals(Long.valueOf(1000L), quantity.getValue().getCent());
    }

    @Test
    @DisplayName("部分发放失败: 账单不置已结算, 重试只补未发放人员")
    void settle_partialFailure_resumesPendingOnly() {
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(bill(
                AppMarketEnum.DividendCondition.STORE_OWNER));
        AppMarketDividendUserBillDTO first = userRow(1L, 201L, "6000", "0");
        AppMarketDividendUserBillDTO second = userRow(2L, 202L, "0", "4000");
        when(appMarketDividendUserBillRepository.listByBillId(BILL_ID))
                .thenReturn(List.of(first, second))
                .thenReturn(List.of(first, issued(second)));
        when(cciIncomeDomain.convert(argThat(req -> req != null && req.getAmount() != null && req.getAmount().getCent() == 30000L)))
                .thenThrow(new IllegalStateException("换算不可用"));
        when(cciIncomeDomain.convert(argThat(req -> req != null && req.getAmount() != null && req.getAmount().getCent() == 20000L)))
                .thenReturn(convertRes("10", "1.2"));

        appMarketDividendDomain.settle(BILL_ID, null);

        verify(appMarketDividendBillRepository, never()).markSettled(any(), any(), any());
        verify(appMarketDividendUserBillRepository, never()).markIssued(eq(1L), any());
        verify(appMarketDividendUserBillRepository).markIssued(eq(2L), any());

        AppMarketDividendUserBillDTO retriedFirst = userRow(1L, 201L, "6000", "0");
        AppMarketDividendUserBillDTO issuedSecond = issued(second);
        when(appMarketDividendUserBillRepository.listByBillId(BILL_ID))
                .thenReturn(List.of(retriedFirst, issuedSecond))
                .thenReturn(List.of(issued(retriedFirst), issuedSecond));
        when(cciIncomeDomain.convert(argThat(req -> req != null && req.getAmount() != null && req.getAmount().getCent() == 30000L)))
                .thenReturn(convertRes("10", "1.2"));
        when(appMarketDividendBillRepository.markSettled(any(), any(), any())).thenReturn(true);

        appMarketDividendDomain.settle(BILL_ID, null);

        verify(appMarketDividendBillRepository).markSettled(eq(BILL_ID), any(), any());
        verify(appMarketPurseApi).purseAdd(eq(retriedFirst.getRecordNo()), eq(201L),
                eq(PurseEnum.Type.CCI_COIN), eq(PurseEnum.AlterType.APPMARKET_REWARD), any());
    }

    @Test
    @DisplayName("当月账单不可结算")
    void settle_currentMonth_throws() {
        AppMarketDividendBillDTO bill = bill(AppMarketEnum.DividendCondition.PARTNER);
        bill.setBillMonth(YearMonth.now().toString());
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(bill);

        assertThrows(BusinessException.class, () -> appMarketDividendDomain.settle(BILL_ID, null));

        verifyNoInteractions(appMarketDividendUserBillRepository, cciIncomeDomain, appMarketPurseApi);
    }

    @Test
    @DisplayName("已结算账单不可重复结算")
    void settle_settled_throws() {
        AppMarketDividendBillDTO bill = bill(AppMarketEnum.DividendCondition.PARTNER);
        bill.setState(AppMarketEnum.DividendBillState.SETTLED);
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(bill);

        assertThrows(BusinessException.class, () -> appMarketDividendDomain.settle(BILL_ID, null));

        verifyNoInteractions(appMarketDividendUserBillRepository, cciIncomeDomain, appMarketPurseApi);
    }

    @Test
    @DisplayName("零金额账单: 直接置已结算且不产生钱包入账")
    void settle_zeroAmount_marksSettledWithoutWallet() {
        AppMarketDividendBillDTO bill = bill(AppMarketEnum.DividendCondition.STORE_OWNER);
        bill.setProjectRevenue(Money.ZERO);
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(bill);
        AppMarketDividendUserBillDTO first = userRow(1L, 201L, "6000", "0");
        AppMarketDividendUserBillDTO second = userRow(2L, 202L, "0", "4000");
        when(appMarketDividendUserBillRepository.listByBillId(BILL_ID))
                .thenReturn(List.of(first, second))
                .thenReturn(List.of(issued(first), issued(second)));
        when(appMarketDividendBillRepository.markSettled(any(), any(), any())).thenReturn(true);

        appMarketDividendDomain.settle(BILL_ID, null);

        verifyNoInteractions(cciIncomeDomain, appMarketPurseApi);
        verify(appMarketDividendUserBillRepository, times(2)).markIssued(any(), any());
        ArgumentCaptor<Money> pool = ArgumentCaptor.forClass(Money.class);
        verify(appMarketDividendBillRepository).markSettled(eq(BILL_ID), pool.capture(), any());
        assertEquals(Long.valueOf(0L), pool.getValue().getCent());
    }

    @Test
    @DisplayName("无人员账单: 直接置已结算")
    void settle_emptyUsers_marksSettled() {
        when(appMarketDividendBillRepository.get(BILL_ID)).thenReturn(bill(
                AppMarketEnum.DividendCondition.PARTNER));
        when(appMarketDividendUserBillRepository.listByBillId(BILL_ID)).thenReturn(List.of());
        when(appMarketDividendBillRepository.markSettled(any(), any(), any())).thenReturn(true);

        appMarketDividendDomain.settle(BILL_ID, null);

        verifyNoInteractions(cciIncomeDomain, appMarketPurseApi);
        verify(appMarketDividendBillRepository).markSettled(eq(BILL_ID), any(), any());
    }

    private AppMarketDividendBillDTO bill(AppMarketEnum.DividendCondition condition) {
        AppMarketDividendBillDTO bill = new AppMarketDividendBillDTO();
        bill.setId(BILL_ID);
        bill.setAppType(AppMarketEnum.AppType.PARTNER_ORDER);
        bill.setBillMonth(BILL_MONTH);
        bill.setState(AppMarketEnum.DividendBillState.PRE_SETTLED);
        bill.setDividendRatio(new BigDecimal("5"));
        bill.setDividendCondition(condition);
        bill.setProjectRevenue(Money.of("10000"));
        return bill;
    }

    private AppMarketDividendUserBillDTO userRow(Long id, Long accountId, String personal, String direct) {
        Money personalAmount = Money.of(personal);
        Money directAmount = Money.of(direct);
        AppMarketDividendUserBillDTO row = new AppMarketDividendUserBillDTO();
        row.setId(id);
        row.setAccountId(accountId);
        row.setPersonalAmount(personalAmount);
        row.setDirectAmount(directAmount);
        row.setTeamAmount(personalAmount.add(directAmount));
        row.setRecordNo("AMD1-" + BILL_MONTH + "-" + accountId);
        row.setStatus(AppMarketEnum.PlanStatus.PENDING_ISSUE);
        return row;
    }

    private AppMarketDividendUserBillDTO issued(AppMarketDividendUserBillDTO source) {
        AppMarketDividendUserBillDTO row = userRow(source.getId(), source.getAccountId(),
                source.getPersonalAmount().getAmount().toPlainString(),
                source.getDirectAmount().getAmount().toPlainString());
        row.setStatus(AppMarketEnum.PlanStatus.ISSUED);
        return row;
    }

    private CciIncomeConvertRes convertRes(String quantity, String unitPrice) {
        CciIncomeConvertRes res = new CciIncomeConvertRes();
        res.setQuantity(new BigDecimal(quantity));
        res.setUnitPrice(new BigDecimal(unitPrice));
        return res;
    }

    private AppMarketDividendBillDTO capturedBill() {
        ArgumentCaptor<AppMarketDividendBillDTO> captor = ArgumentCaptor.forClass(AppMarketDividendBillDTO.class);
        verify(appMarketDividendBillRepository).save(captor.capture());
        return captor.getValue();
    }

    @SuppressWarnings("unchecked")
    private List<AppMarketDividendUserBillDTO> capturedUserRows() {
        ArgumentCaptor<List<AppMarketDividendUserBillDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(appMarketDividendUserBillRepository).saveBatch(captor.capture());
        return captor.getValue();
    }

    private AppMarketBaseConfig config(String ratio, AppMarketEnum.DividendCondition condition) {
        AppMarketBaseConfig config = new AppMarketBaseConfig();
        config.setMonthlyDividendRatio(new BigDecimal(ratio));
        config.setDividendCondition(condition);
        config.setDividendAwardName("生态共建回馈激励");
        return config;
    }

    private AppMarketPerformanceSummaryDTO summary(Long accountId, String personal, String direct) {
        Money personalAmount = Money.of(personal);
        Money directAmount = Money.of(direct);
        AppMarketPerformanceSummaryDTO summary = new AppMarketPerformanceSummaryDTO();
        summary.setAccountId(accountId);
        summary.setPersonalAmount(personalAmount);
        summary.setDirectAmount(directAmount);
        summary.setTeamAmount(personalAmount.add(directAmount));
        return summary;
    }
}
