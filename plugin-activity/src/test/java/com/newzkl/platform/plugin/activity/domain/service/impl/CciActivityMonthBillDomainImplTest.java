package com.newzkl.platform.plugin.activity.domain.service.impl;

import com.newzkl.platform.base.biz.market.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciActivityMonthBillRepository;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciActivityMonthUserBillRepository;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciActivityOrderRelationRepository;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityMonthBillDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityMonthUserBillDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityOrderRelationDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciMonthAggregationDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciMonthRevenueRowDTO;
import com.newzkl.platform.plugin.activity.model.res.CciBillSettleInfoRes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CCI 活动月账单领域服务测试
 *
 * <p>覆盖说明页算例 (A/B1/B2/C1/C2 五人树) 的业绩/占比/分红复现, 重算式累加防重,
 * 结算状态机 (当月拒绝/已结算拒绝/入账失败保持待结算/重试幂等续跑);
 * Money 无自定义 equals, 金额断言一律 ArgumentCaptor + BigDecimal compareTo</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
class CciActivityMonthBillDomainImplTest {

    private static final String BILL_MONTH = "2026-11";

    /** 账单行ID (个人结算行 billId 关联) */
    private static final Long BILL_ID = 9L;

    /** 五人树账号: A 根, B1/B2 直推 A, C1/C2 直推 B1 */
    private static final Long A = 100L;
    private static final Long B1 = 200L;
    private static final Long B2 = 300L;
    private static final Long C1 = 400L;
    private static final Long C2 = 500L;

    @Mock
    private CciActivityMonthBillRepository cciActivityMonthBillRepository;
    @Mock
    private CciActivityMonthUserBillRepository cciActivityMonthUserBillRepository;
    @Mock
    private CciActivityOrderRelationRepository cciActivityOrderRelationRepository;
    @Mock
    private org.springframework.transaction.PlatformTransactionManager transactionManager;
    @Mock
    private AccountApi accountApi;
    @Mock
    private DictApi dictApi;
    @Mock
    private PurseApi purseApi;
    @Mock
    private com.newzkl.platform.base.biz.auth.domain.adapt.api.AccountApi bizAuthAccountApi;

    @InjectMocks
    private CciActivityMonthBillDomainImpl domain;

    // ---------- advanceMonthBill 说明页算例 ----------

    @Test
    @DisplayName("说明页算例: 五人树 A(4w)/B1(2w)/B2(1w)/C1(2w)/C2(1w), 业绩/占比/预结算CCI 与表格一致")
    void advanceMonthBillExampleTree() {
        when(cciActivityMonthBillRepository.byMonthAndType(BILL_MONTH, CciActivityEnum.ActivityType.CCI)).thenReturn(waitSettleBill());
        when(cciActivityOrderRelationRepository.listRevenueWindow(any(), any(), anyLong(), anyInt()))
                .thenReturn(exampleRows())
                .thenReturn(List.of());
        stubExampleTree();
        when(dictApi.get(anyLong())).thenReturn("{\"monthlyDividendRatio\":5.00}");
        when(cciActivityOrderRelationRepository.aggregateByWindow(any(), any())).thenReturn(agg(5, "100000"));

        int count = domain.advanceMonthBill(BILL_MONTH);

        assertEquals(5, count);
        Map<Long, CciActivityMonthUserBillDTO> byAccount = captureCreatedUsers(5);
        // A: 个人 4w/直推 3w(B1+B2)/团队 7w/占比 43.75%/预结算 5000×43.75% = 2187.5
        assertUser(byAccount.get(A), "40000", "30000", "70000", "0.4375", "2187.50");
        // B1: 个人 2w/直推 3w(C1+C2)/团队 5w/占比 31.25%/预结算 1562.5
        assertUser(byAccount.get(B1), "20000", "30000", "50000", "0.3125", "1562.50");
        // B2: 个人 1w/直推 0/团队 1w/占比 6.25%/预结算 312.5
        assertUser(byAccount.get(B2), "10000", "0", "10000", "0.0625", "312.50");
        // C1: 个人 2w/直推 0/团队 2w/占比 12.5%/预结算 625
        assertUser(byAccount.get(C1), "20000", "0", "20000", "0.1250", "625.00");
        // C2: 个人 1w/直推 0/团队 1w/占比 6.25%/预结算 312.5
        assertUser(byAccount.get(C2), "10000", "0", "10000", "0.0625", "312.50");
        // 账单回填: 预结算分红 = 项目月营收 10w × 5% = 5000, 销售总业绩 = Σ团队业绩 16w (比例不落库)
        ArgumentCaptor<Money> dividendCaptor = ArgumentCaptor.forClass(Money.class);
        ArgumentCaptor<Money> totalSalesCaptor = ArgumentCaptor.forClass(Money.class);
        verify(cciActivityMonthBillRepository).fillDividend(eq(BILL_MONTH), eq(CciActivityEnum.ActivityType.CCI),
                dividendCaptor.capture(), totalSalesCaptor.capture());
        assertEquals(0, dividendCaptor.getValue().getAmount().compareTo(new BigDecimal("5000")));
        assertEquals(0, totalSalesCaptor.getValue().getAmount().compareTo(new BigDecimal("160000")));
    }

    @Test
    @DisplayName("无树账号 (ancestorChain 空链): 直推业绩缺失不抛错, 该上级行不生成")
    void advanceMonthBillNoTreeAccount() {
        when(cciActivityMonthBillRepository.byMonthAndType(BILL_MONTH, CciActivityEnum.ActivityType.CCI)).thenReturn(waitSettleBill());
        when(cciActivityOrderRelationRepository.listRevenueWindow(any(), any(), anyLong(), anyInt()))
                .thenReturn(List.of(row(1L, A, "40000")))
                .thenReturn(List.of());
        when(accountApi.ancestorChain(eq(A), eq(1))).thenReturn(List.of());
        when(dictApi.get(anyLong())).thenReturn("{\"monthlyDividendRatio\":5.00}");
        when(cciActivityOrderRelationRepository.aggregateByWindow(any(), any())).thenReturn(agg(1, "40000"));

        int count = domain.advanceMonthBill(BILL_MONTH);

        assertEquals(1, count);
        Map<Long, CciActivityMonthUserBillDTO> byAccount = captureCreatedUsers(1);
        assertUser(byAccount.get(A), "40000", "0", "40000", "1.0000", "2000.00");
    }

    @Test
    @DisplayName("账单行缺失 (周期无订单) 空跑返回 0")
    void advanceMonthBillNoBillSkipped() {
        when(cciActivityMonthBillRepository.byMonthAndType(BILL_MONTH, CciActivityEnum.ActivityType.CCI)).thenReturn(null);
        assertEquals(0, domain.advanceMonthBill(BILL_MONTH));
        verify(cciActivityOrderRelationRepository, never()).listRevenueWindow(any(), any(), anyLong(), anyInt());
    }

    @Test
    @DisplayName("已结算账单整周期跳过, 个人记录不覆盖")
    void advanceMonthBillSettledSkipped() {
        CciActivityMonthBillDTO bill = waitSettleBill();
        bill.setState(CciActivityEnum.BillState.SETTLED);
        when(cciActivityMonthBillRepository.byMonthAndType(BILL_MONTH, CciActivityEnum.ActivityType.CCI)).thenReturn(bill);
        assertEquals(0, domain.advanceMonthBill(BILL_MONTH));
        verify(cciActivityMonthUserBillRepository, never()).create(any());
        verify(cciActivityMonthBillRepository, never()).fillDividend(anyString(), any(), any(), any());
    }

    @Test
    @DisplayName("结算竞态: 落库段内账单已流转已结算, 个人行不新增不覆盖")
    void advanceMonthBillSettledMidRunSkipped() {
        CciActivityMonthBillDTO settled = waitSettleBill();
        settled.setState(CciActivityEnum.BillState.SETTLED);
        // 扫描段读到待结算, 落库段事务内重读已流转已结算 (结算先完成)
        when(cciActivityMonthBillRepository.byMonthAndType(BILL_MONTH, CciActivityEnum.ActivityType.CCI))
                .thenReturn(waitSettleBill(), settled);
        when(cciActivityOrderRelationRepository.listRevenueWindow(any(), any(), anyLong(), anyInt()))
                .thenReturn(List.of(row(1L, A, "40000")))
                .thenReturn(List.of());
        when(accountApi.ancestorChain(eq(A), eq(1))).thenReturn(List.of());
        when(cciActivityOrderRelationRepository.aggregateByWindow(any(), any())).thenReturn(agg(1, "40000"));

        assertEquals(0, domain.advanceMonthBill(BILL_MONTH));

        verify(cciActivityMonthUserBillRepository, never()).create(any());
        verify(cciActivityMonthUserBillRepository, never()).updateStat(anyString(), anyLong(), any(), any(), any(), any(), any());
        verify(cciActivityMonthBillRepository, never()).fillDividend(anyString(), any(), any(), any());
        verify(cciActivityMonthBillRepository, never()).refreshAggregation(anyString(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("字典比例解析失败按 0 兜底, 任务不失败")
    void advanceMonthBillDictBrokenFallbackZero() {
        when(cciActivityMonthBillRepository.byMonthAndType(BILL_MONTH, CciActivityEnum.ActivityType.CCI)).thenReturn(waitSettleBill());
        when(cciActivityOrderRelationRepository.listRevenueWindow(any(), any(), anyLong(), anyInt()))
                .thenReturn(List.of(row(1L, A, "40000")))
                .thenReturn(List.of());
        when(accountApi.ancestorChain(eq(A), eq(1))).thenReturn(List.of());
        when(dictApi.get(anyLong())).thenThrow(new RuntimeException("dict down"));
        when(cciActivityOrderRelationRepository.aggregateByWindow(any(), any())).thenReturn(agg(1, "40000"));

        assertEquals(1, domain.advanceMonthBill(BILL_MONTH));
        Map<Long, CciActivityMonthUserBillDTO> byAccount = captureCreatedUsers(1);
        assertEquals(0, byAccount.get(A).getPreSettleCci().getAmount().compareTo(BigDecimal.ZERO));
    }

    // ---------- refreshBillSummary 当月周期刷新 (只回填汇总, 不落个人行) ----------

    @Test
    @DisplayName("当月刷新只回填汇总列: 销售总业绩/预结算分红落账单, 个人结算行不生成")
    void refreshBillSummaryOnlyBackfillNoUserRows() {
        when(cciActivityMonthBillRepository.byMonthAndType(BILL_MONTH, CciActivityEnum.ActivityType.CCI)).thenReturn(waitSettleBill());
        when(cciActivityOrderRelationRepository.listRevenueWindow(any(), any(), anyLong(), anyInt()))
                .thenReturn(exampleRows())
                .thenReturn(List.of());
        stubExampleTree();
        when(dictApi.get(anyLong())).thenReturn("{\"monthlyDividendRatio\":5.00}");
        when(cciActivityOrderRelationRepository.aggregateByWindow(any(), any())).thenReturn(agg(5, "100000"));

        assertEquals(1, domain.refreshBillSummary(BILL_MONTH));

        // 个人结算行完全不动
        verify(cciActivityMonthUserBillRepository, never()).create(any());
        verify(cciActivityMonthUserBillRepository, never()).updateStat(anyString(), anyLong(), any(), any(), any(), any(), any());
        // 汇总回填: 预结算分红 5000, 销售总业绩 = Σ团队业绩 16w (比例不落库)
        ArgumentCaptor<Money> dividendCaptor = ArgumentCaptor.forClass(Money.class);
        ArgumentCaptor<Money> totalSalesCaptor = ArgumentCaptor.forClass(Money.class);
        verify(cciActivityMonthBillRepository).fillDividend(eq(BILL_MONTH), eq(CciActivityEnum.ActivityType.CCI),
                dividendCaptor.capture(), totalSalesCaptor.capture());
        assertEquals(0, dividendCaptor.getValue().getAmount().compareTo(new BigDecimal("5000")));
        assertEquals(0, totalSalesCaptor.getValue().getAmount().compareTo(new BigDecimal("160000")));
        verify(cciActivityMonthBillRepository).refreshAggregation(eq(BILL_MONTH), eq(CciActivityEnum.ActivityType.CCI),
                eq(5), any(), any(), any());
    }

    @Test
    @DisplayName("当月刷新: 账单行缺失空跑, 已结算账单跳过")
    void refreshBillSummaryEmptyAndSettledSkipped() {
        when(cciActivityMonthBillRepository.byMonthAndType(BILL_MONTH, CciActivityEnum.ActivityType.CCI)).thenReturn(null);
        assertEquals(0, domain.refreshBillSummary(BILL_MONTH));
        verify(cciActivityOrderRelationRepository, never()).listRevenueWindow(any(), any(), anyLong(), anyInt());

        CciActivityMonthBillDTO settled = waitSettleBill();
        settled.setState(CciActivityEnum.BillState.SETTLED);
        when(cciActivityMonthBillRepository.byMonthAndType(BILL_MONTH, CciActivityEnum.ActivityType.CCI)).thenReturn(settled);
        assertEquals(0, domain.refreshBillSummary(BILL_MONTH));
        verify(cciActivityOrderRelationRepository, never()).listRevenueWindow(any(), any(), anyLong(), anyInt());
        verify(cciActivityMonthBillRepository, never()).fillDividend(anyString(), any(), any(), any());
    }

    // ---------- accumulateOnBind 增量累加 ----------

    @Test
    @DisplayName("窗口首单首建累加: 订单/人数/商品数各 +1, 营收累加商品金额")
    void accumulateOnBindFirstOrderDeltas() {
        stubWindowNoDuplicate();

        domain.accumulateOnBind(relation(1L, A, "40000"), LocalDateTime.of(2026, 11, 5, 10, 0));

        verifyDeltas(1, 1, 1, "40000");
    }

    @Test
    @DisplayName("窗口已有同下单人与同商品: 人数/商品数不重复累加, 仅订单数与营收累加")
    void accumulateOnBindExistingBuyerAndSpu() {
        when(cciActivityOrderRelationRepository.existsBuyerInWindow(any(), any(), anyLong(), anyLong())).thenReturn(1);
        when(cciActivityOrderRelationRepository.existsSpuInWindow(any(), any(), anyLong(), anyLong())).thenReturn(1);

        domain.accumulateOnBind(relation(1L, A, "20000"), LocalDateTime.of(2026, 11, 8, 10, 0));

        verifyDeltas(1, 0, 0, "20000");
    }

    @Test
    @DisplayName("关联快照缺失 (无下单人/无SPU/无商品金额): 去重查询跳过, 对应增量按 0")
    void accumulateOnBindNullSnapshots() {
        domain.accumulateOnBind(relation(3L, null, null), LocalDateTime.of(2026, 11, 8, 10, 0));

        verify(cciActivityOrderRelationRepository, never()).existsBuyerInWindow(any(), any(), anyLong(), anyLong());
        verify(cciActivityOrderRelationRepository, never()).existsSpuInWindow(any(), any(), anyLong(), anyLong());
        verifyDeltas(1, 0, 0, "0");
    }

    // ---------- settleInfo / settle ----------

    @Test
    @DisplayName("结算弹窗: 比例取当前配置, 营收/预结算分红取账单行快照")
    void settleInfoReturnsConfigAndSnapshot() {
        when(cciActivityMonthBillRepository.byId(BILL_ID)).thenReturn(waitSettleBill());
        when(dictApi.get(anyLong())).thenReturn("{\"monthlyDividendRatio\":6.50}");

        CciBillSettleInfoRes res = domain.settleInfo(BILL_ID);

        assertEquals(0, res.getDividendRatio().compareTo(new BigDecimal("6.50")));
        assertEquals(0, res.getProjectRevenue().getAmount().compareTo(new BigDecimal("100000")));
        assertEquals(0, res.getPreSettleDividend().getAmount().compareTo(new BigDecimal("5000")));
    }

    @Test
    @DisplayName("当月账单不可结算 (D6)")
    void settleCurrentMonthRejected() {
        CciActivityMonthBillDTO currentMonthBill = waitSettleBill();
        currentMonthBill.setBillMonth(YearMonth.now().toString());
        when(cciActivityMonthBillRepository.byId(BILL_ID)).thenReturn(currentMonthBill);
        assertThrows(BusinessException.class, () -> domain.settle(BILL_ID, Money.of("80000")));
        verify(cciActivityMonthBillRepository, never()).markSettled(anyString(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("已结算账单重复结算拒绝")
    void settleSettledRejected() {
        CciActivityMonthBillDTO bill = waitSettleBill();
        bill.setState(CciActivityEnum.BillState.SETTLED);
        when(cciActivityMonthBillRepository.byId(BILL_ID)).thenReturn(bill);
        assertThrows(BusinessException.class, () -> domain.settle(BILL_ID, Money.of("80000")));
        verify(purseApi, never()).purseAdd(anyString(), anyLong(), any(), any(), any());
    }

    @Test
    @DisplayName("结算算例: 调整后最终值 8w × 结算时点配置比例 5% = 实际分红 4000, 比例快照随结算落库")
    void settleComputesAndCredits() {
        when(cciActivityMonthBillRepository.byId(BILL_ID)).thenReturn(waitSettleBill("130000"));
        when(dictApi.get(anyLong())).thenReturn("{\"monthlyDividendRatio\":5.00}");
        when(cciActivityMonthUserBillRepository.listByBillMonth(BILL_MONTH)).thenReturn(List.of(
                user(A, "0.4375", "70000"), user(B1, "0.3125", "50000"), user(B2, "0.0625", "10000")));

        domain.settle(BILL_ID, Money.of("80000"));

        // bizNo = BILL:{billMonth}:{accountId}, 科目 CCI, 类型复用 COMMISSION; 金额按入参顺序逐人断言
        ArgumentCaptor<String> bizNoCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Money> cciCaptor = ArgumentCaptor.forClass(Money.class);
        verify(purseApi, times(3)).purseAdd(bizNoCaptor.capture(), anyLong(),
                eq(PurseEnum.Type.CCI), eq(PurseEnum.AlterType.COMMISSION), cciCaptor.capture());
        assertEquals(List.of("BILL:2026-11:100", "BILL:2026-11:200", "BILL:2026-11:300"), bizNoCaptor.getAllValues());
        // 80000 × 5% = 4000, A 43.75% → 1750, B1 31.25% → 1250, B2 6.25% → 250
        List<String> expected = List.of("1750.00", "1250.00", "250.00");
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(0, cciCaptor.getAllValues().get(i).getAmount().compareTo(new BigDecimal(expected.get(i))),
                    "实际结算CCI: bizNo=" + bizNoCaptor.getAllValues().get(i));
        }
        verify(cciActivityMonthUserBillRepository, times(3)).markEntered(eq(BILL_MONTH), anyLong());
        ArgumentCaptor<BigDecimal> ratioCaptor = ArgumentCaptor.forClass(BigDecimal.class);
        ArgumentCaptor<Money> revenueCaptor = ArgumentCaptor.forClass(Money.class);
        ArgumentCaptor<Money> dividendCaptor = ArgumentCaptor.forClass(Money.class);
        verify(cciActivityMonthBillRepository).markSettled(eq(BILL_MONTH), eq(CciActivityEnum.ActivityType.CCI), ratioCaptor.capture(),
                revenueCaptor.capture(), dividendCaptor.capture(), any());
        assertEquals(0, ratioCaptor.getValue().compareTo(new BigDecimal("5.00")));
        assertEquals(0, revenueCaptor.getValue().getAmount().compareTo(new BigDecimal("80000")));
        assertEquals(0, dividendCaptor.getValue().getAmount().compareTo(new BigDecimal("4000")));
    }

    @Test
    @DisplayName("入账单条失败: 抛错终止, 账单保持待结算, 已入账行已标记")
    void settleCreditFailureKeepsWaitSettle() {
        when(cciActivityMonthBillRepository.byId(BILL_ID)).thenReturn(waitSettleBill("120000"));
        when(dictApi.get(anyLong())).thenReturn("{\"monthlyDividendRatio\":5.00}");
        when(cciActivityMonthUserBillRepository.listByBillMonth(BILL_MONTH)).thenReturn(List.of(
                user(A, "0.4375", "70000"), user(B1, "0.3125", "50000")));
        doNothing().when(purseApi).purseAdd(anyString(), anyLong(), any(), any(), any());
        doThrow(new RuntimeException("purse down"))
                .when(purseApi).purseAdd(eq("BILL:2026-11:200"), eq(B1), any(), any(), any());

        assertThrows(RuntimeException.class, () -> domain.settle(BILL_ID, Money.of("80000")));

        verify(cciActivityMonthUserBillRepository, times(1)).markEntered(eq(BILL_MONTH), anyLong());
        verify(cciActivityMonthBillRepository, never()).markSettled(anyString(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("重试幂等续跑: 已入账 (ENTERED) 行跳过入账, 待入账行续跑")
    void settleRetrySkipsEntered() {
        when(cciActivityMonthBillRepository.byId(BILL_ID)).thenReturn(waitSettleBill("120000"));
        when(dictApi.get(anyLong())).thenReturn("{\"monthlyDividendRatio\":5.00}");
        CciActivityMonthUserBillDTO entered = user(A, "0.4375", "70000");
        entered.setEntryState(CciActivityEnum.CommissionState.ENTERED);
        when(cciActivityMonthUserBillRepository.listByBillMonth(BILL_MONTH)).thenReturn(List.of(
                entered, user(B1, "0.3125", "50000")));

        domain.settle(BILL_ID, Money.of("80000"));

        verify(purseApi, times(1)).purseAdd(anyString(), anyLong(), any(), any(), any());
        verify(purseApi).purseAdd(eq("BILL:2026-11:200"), eq(B1), any(), any(), any());
    }

    @Test
    @DisplayName("兜底1: 个人行缺失且账单有营收 → 锁内自动补跑月度任务生成后正常结算")
    void settleAutoRunsAdvanceWhenUserRowsMissing() {
        CciActivityMonthBillDTO bill = waitSettleBill("40000");
        when(cciActivityMonthBillRepository.byId(BILL_ID)).thenReturn(bill);
        when(cciActivityMonthBillRepository.byMonthAndType(BILL_MONTH, CciActivityEnum.ActivityType.CCI)).thenReturn(bill);
        when(cciActivityOrderRelationRepository.listRevenueWindow(any(), any(), anyLong(), anyInt()))
                .thenReturn(List.of(row(1L, A, "40000")))
                .thenReturn(List.of());
        when(accountApi.ancestorChain(eq(A), eq(1))).thenReturn(List.of());
        when(dictApi.get(anyLong())).thenReturn("{\"monthlyDividendRatio\":5.00}");
        when(cciActivityOrderRelationRepository.aggregateByWindow(any(), any())).thenReturn(agg(1, "40000"));
        when(cciActivityMonthUserBillRepository.listByBillMonth(BILL_MONTH))
                .thenReturn(List.of())
                .thenReturn(List.of(user(A, "1.0000", "40000")));

        domain.settle(BILL_ID, Money.of("40000"));

        // 补跑生成了个人行, 并正常完成结算入账
        verify(cciActivityMonthUserBillRepository).create(any());
        verify(purseApi, times(1)).purseAdd(eq("BILL:2026-11:100"), eq(A), any(), any(), any());
        verify(cciActivityMonthBillRepository).markSettled(eq(BILL_MONTH), eq(CciActivityEnum.ActivityType.CCI),
                any(), any(), any(), any());
    }

    @Test
    @DisplayName("兜底2: Σ个人行团队业绩 ≠ 账单销售总业绩 → 拦截提示重跑, 不入账不结算")
    void settleTeamSumMismatchRejected() {
        when(cciActivityMonthBillRepository.byId(BILL_ID)).thenReturn(waitSettleBill("130000"));
        when(cciActivityMonthUserBillRepository.listByBillMonth(BILL_MONTH)).thenReturn(List.of(
                user(A, "0.4375", "70000"), user(B1, "0.3125", "50000")));

        assertThrows(BusinessException.class, () -> domain.settle(BILL_ID, Money.of("80000")));

        verify(purseApi, never()).purseAdd(anyString(), anyLong(), any(), any(), any());
        verify(cciActivityMonthBillRepository, never()).markSettled(anyString(), any(), any(), any(), any(), any());
    }

    // ---------- 工具 ----------

    private CciActivityMonthBillDTO waitSettleBill() {
        CciActivityMonthBillDTO bill = new CciActivityMonthBillDTO();
        bill.setId(BILL_ID);
        bill.setBillMonth(BILL_MONTH);
        bill.setProjectRevenue(Money.of("100000"));
        // 分红比例未结算行不落库 (结算时才落快照), 故不设置
        bill.setPreSettleDividend(Money.of("5000"));
        bill.setState(CciActivityEnum.BillState.WAIT_SETTLE);
        return bill;
    }

    private CciActivityMonthBillDTO waitSettleBill(String totalSales) {
        CciActivityMonthBillDTO bill = waitSettleBill();
        bill.setTotalSalesAmount(Money.of(totalSales));
        return bill;
    }

    private List<CciMonthRevenueRowDTO> exampleRows() {
        return List.of(
                row(1L, A, "40000"),
                row(2L, B1, "20000"),
                row(3L, B2, "10000"),
                row(4L, C1, "20000"),
                row(5L, C2, "10000"));
    }

    private CciMonthRevenueRowDTO row(Long orderId, Long buyer, String amount) {
        CciMonthRevenueRowDTO row = new CciMonthRevenueRowDTO();
        row.setOrderId(orderId);
        row.setReporterAccountId(buyer);
        // 关联表 goods_amount 为 bigint 分口径, 测试入参按元字符串换算
        row.setGoodsAmount(Money.of(amount).getCent());
        return row;
    }

    private void stubExampleTree() {
        when(accountApi.ancestorChain(eq(A), eq(1))).thenReturn(List.of());
        when(accountApi.ancestorChain(eq(B1), eq(1))).thenReturn(List.of(A));
        when(accountApi.ancestorChain(eq(B2), eq(1))).thenReturn(List.of(A));
        when(accountApi.ancestorChain(eq(C1), eq(1))).thenReturn(List.of(B1));
        when(accountApi.ancestorChain(eq(C2), eq(1))).thenReturn(List.of(B1));
    }

    private CciMonthAggregationDTO agg(int orderCount, String total) {
        CciMonthAggregationDTO agg = new CciMonthAggregationDTO();
        agg.setOrderCount(orderCount);
        agg.setGoodsCount(orderCount);
        agg.setUserCount(orderCount);
        // 关联表 goods_amount 求和为 bigint 分口径, 测试入参按元字符串换算
        agg.setGoodsAmountTotal(Money.of(total).getCent());
        return agg;
    }

    private CciActivityOrderRelationDTO relation(Long orderId, Long buyer, String amount) {
        CciActivityOrderRelationDTO dto = new CciActivityOrderRelationDTO();
        dto.setOrderId(orderId);
        dto.setReporterAccountId(buyer);
        if (orderId != null && orderId == 1L) {
            dto.setSpuId(9001L);
        }
        dto.setGoodsAmount(amount == null ? null : Money.of(amount));
        return dto;
    }

    private void stubWindowNoDuplicate() {
        when(cciActivityOrderRelationRepository.existsBuyerInWindow(any(), any(), anyLong(), anyLong())).thenReturn(0);
        when(cciActivityOrderRelationRepository.existsSpuInWindow(any(), any(), anyLong(), anyLong())).thenReturn(0);
    }

    private void verifyDeltas(int orderDelta, int goodsDelta, int userDelta, String revenue) {
        ArgumentCaptor<Money> revenueCaptor = ArgumentCaptor.forClass(Money.class);
        verify(cciActivityMonthBillRepository).accumulateBindDelta(eq(BILL_MONTH), eq(CciActivityEnum.ActivityType.CCI),
                eq(orderDelta), eq(goodsDelta), eq(userDelta), revenueCaptor.capture());
        assertEquals(0, revenueCaptor.getValue().getAmount().compareTo(new BigDecimal(revenue)));
    }

    private CciActivityMonthUserBillDTO user(Long accountId, String ratio, String teamAmount) {
        CciActivityMonthUserBillDTO dto = new CciActivityMonthUserBillDTO();
        dto.setBillMonth(BILL_MONTH);
        dto.setAccountId(accountId);
        dto.setTeamRatio(new BigDecimal(ratio));
        dto.setTeamAmount(Money.of(teamAmount));
        return dto;
    }

    private Map<Long, CciActivityMonthUserBillDTO> captureCreatedUsers(int expected) {
        ArgumentCaptor<CciActivityMonthUserBillDTO> captor = ArgumentCaptor.forClass(CciActivityMonthUserBillDTO.class);
        verify(cciActivityMonthUserBillRepository, times(expected)).create(captor.capture());
        return captor.getAllValues().stream()
                .collect(Collectors.toMap(CciActivityMonthUserBillDTO::getAccountId, Function.identity()));
    }

    private void assertUser(CciActivityMonthUserBillDTO user, String personal, String direct,
                            String team, String ratio, String preCci) {
        assertEquals(0, user.getPersonalAmount().getAmount().compareTo(new BigDecimal(personal)),
                "个人业绩: accountId=" + user.getAccountId());
        assertEquals(0, user.getDirectAmount().getAmount().compareTo(new BigDecimal(direct)),
                "直推业绩: accountId=" + user.getAccountId());
        assertEquals(0, user.getTeamAmount().getAmount().compareTo(new BigDecimal(team)),
                "团队业绩: accountId=" + user.getAccountId());
        assertEquals(0, user.getTeamRatio().compareTo(new BigDecimal(ratio)),
                "团队业绩占比: accountId=" + user.getAccountId());
        assertEquals(0, user.getPreSettleCci().getAmount().compareTo(new BigDecimal(preCci)),
                "预结算CCI: accountId=" + user.getAccountId());
        assertEquals(BILL_ID, user.getBillId(), "月账单ID关联: accountId=" + user.getAccountId());
        assertNull(user.getEntryState());
    }
}
