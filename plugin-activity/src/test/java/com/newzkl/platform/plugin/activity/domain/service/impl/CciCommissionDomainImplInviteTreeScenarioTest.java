package com.newzkl.platform.plugin.activity.domain.service.impl;

import com.newzkl.platform.base.biz.market.domain.adapt.api.AccountApi;
import com.newzkl.platform.plugin.activity.domain.adapt.api.OrderApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.PurseApi;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciCommissionRecordRepository;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityDomain;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityOrderRelationDomain;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityAggregateDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityAwardDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciCommissionOrderDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciCommissionRecordDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.same;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CCI 分佣真实场景测试 (invite_tree 绑定关系联调用例)
 *
 * <p>复现 dev 库真实数据: 下单人 841333562827845 (invite_tree descendant) 下单购买
 * 活动 874658143765893 商品, 邀请链仅 1 代 (ancestor 842100139267589, depth=1, enable=1);
 * 验证佣金按活动奖励配置折算落待入账记录, 结算节点事件到达后入账钱包并置已入账</p>
 *
 * <p>奖励配置对齐 cci_activity.awards 现行口径 (gen0/gen1 均为百分比):
 * PERCENT = 订单商品金额 × rate / 100, FIXED = 配置值直发; 若库中配置调整,
 * 同步改 fixture 的 rate/cci 配置再跑</p>
 */
@ExtendWith(MockitoExtension.class)
class CciCommissionDomainImplInviteTreeScenarioTest {

    /** dev_platform.invite_tree 下单人 (descendant, 被邀请人) */
    private static final Long REPORTER = 841333562827845L;
    /** dev_platform.invite_tree 直接邀请人 (ancestor, depth=1) → gen1 受益人 */
    private static final Long INVITER = 842100139267589L;
    /** dev_platform.cci_activity 活动 id */
    private static final Long ACTIVITY_ID = 874658143765893L;

    private static final Long ORDER_ID = 99001L;
    private static final String ORDER_NO = "GO20261126CCI99001";

    /** 订单实付 100 元 */
    private static final Money PAY_AMOUNT = Money.of("100.00");
    /** 订单商品金额 80 元 (% 奖励折算基数, 与实付刻意区分) */
    private static final Money GOODS_AMOUNT = Money.of("80.00");
    /** gen0 (下单人本人) 佣金 10% × 商品金额 80, CCI 固定 2 个 */
    private static final Money GEN0_BALANCE = Money.of("8.00");
    private static final Money GEN0_CCI = Money.of("2.00");
    /** gen1 (直接邀请人) 佣金 5% × 商品金额 80, CCI 固定 1 个 */
    private static final Money GEN1_BALANCE = Money.of("4.00");
    private static final Money GEN1_CCI = Money.of("1.00");

    @Mock
    private CciCommissionRecordRepository cciCommissionRecordRepository;
    @Mock
    private CciActivityDomain cciActivityDomain;
    @Mock
    private OrderApi orderApi;
    @Mock
    private AccountApi accountApi;
    @Mock
    private PurseApi purseApi;
    @Mock
    private CciActivityOrderRelationDomain cciActivityOrderRelationDomain;

    @InjectMocks
    private CciCommissionDomainImpl cciCommissionDomain;

    @Test
    @DisplayName("真实绑定场景-PAY_FINISH 节点: 支付事件当场算佣入账, gen0/gen1 双科目进钱包, gen2-4 链缺跳过")
    void payFinishOrderShouldGrantAndCreditAtOnce() {
        when(orderApi.commissionBase(ORDER_ID)).thenReturn(order(CciActivityEnum.SettleNode.PAY_FINISH));
        when(accountApi.ancestorChain(REPORTER, CciCommissionDomainImpl.MAX_GENERATION)).thenReturn(List.of(INVITER));
        when(cciActivityDomain.detailAggregate(ACTIVITY_ID)).thenReturn(aggregate());
        List<CciCommissionRecordDTO> persisted = persistedRecords();
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(List.of(), persisted);
        when(cciCommissionRecordRepository.batchCreate(anyList())).thenReturn(2);
        markEnteredMutates(persisted);

        int count = cciCommissionDomain.grantCommissions(ORDER_ID);

        assertEquals(2, count);
        assertBuiltRecords();
        // 入账: gen0=下单人本人, gen1=邀请人, 双科目 COMMISSION
        verify(purseApi).purseAdd(eq("CCR1"), eq(REPORTER), eq(PurseEnum.Type.BALANCE), eq(PurseEnum.AlterType.COMMISSION), same(GEN0_BALANCE));
        verify(purseApi).purseAdd(eq("CCR1"), eq(REPORTER), eq(PurseEnum.Type.CCI), eq(PurseEnum.AlterType.COMMISSION), same(GEN0_CCI));
        verify(purseApi).purseAdd(eq("CCR2"), eq(INVITER), eq(PurseEnum.Type.BALANCE), eq(PurseEnum.AlterType.COMMISSION), same(GEN1_BALANCE));
        verify(purseApi).purseAdd(eq("CCR2"), eq(INVITER), eq(PurseEnum.Type.CCI), eq(PurseEnum.AlterType.COMMISSION), same(GEN1_CCI));
        verify(cciCommissionRecordRepository).updateState(List.of(1L, 2L), CciActivityEnum.CommissionState.ENTERED);
        // 回填关联表分佣总额: 余额 8+4=12, CCI 2+1=3
        ArgumentCaptor<Money> balanceCaptor = ArgumentCaptor.forClass(Money.class);
        ArgumentCaptor<Money> cciCaptor = ArgumentCaptor.forClass(Money.class);
        verify(cciActivityOrderRelationDomain).updateCommissionTotal(eq(ORDER_ID), balanceCaptor.capture(), cciCaptor.capture());
        assertEquals(12.0, balanceCaptor.getValue().getAmount().doubleValue());
        assertEquals(3.0, cciCaptor.getValue().getAmount().doubleValue());
    }

    @Test
    @DisplayName("真实绑定场景-SETTLED 节点: 支付事件只挂账待入账不入账, 供应商结算完成事件到达才入账")
    void settledNodeOrderShouldWaitEntryThenCreditOnNode() {
        when(orderApi.commissionBase(ORDER_ID)).thenReturn(order(CciActivityEnum.SettleNode.SETTLED));
        when(accountApi.ancestorChain(REPORTER, CciCommissionDomainImpl.MAX_GENERATION)).thenReturn(List.of(INVITER));
        when(cciActivityDomain.detailAggregate(ACTIVITY_ID)).thenReturn(aggregate());
        List<CciCommissionRecordDTO> persisted = persistedRecords();
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(List.of(), persisted);
        when(cciCommissionRecordRepository.batchCreate(anyList())).thenReturn(2);

        // 第一段: 支付完成事件 → 只建 WAIT_ENTRY 挂账, 钱包零动账
        int count = cciCommissionDomain.grantCommissions(ORDER_ID);

        assertEquals(2, count);
        assertBuiltRecords();
        verify(purseApi, never()).purseAdd(anyString(), any(), any(), any(), any());
        verify(cciCommissionRecordRepository, never()).updateState(anyList(), any());
        verify(cciActivityOrderRelationDomain, never()).updateCommissionTotal(any(), any(), any());

        // 第二段: ORDER_SETTLE_DONE 事件到达 → 待入账记录逐条入账并置已入账
        markEnteredMutates(persisted);
        int credited = cciCommissionDomain.grantCommissionsForNode(ORDER_ID, CciActivityEnum.SettleNode.SETTLED);

        assertEquals(2, credited);
        // 两段合计只建一次记录, 第二段续用不重建
        verify(cciCommissionRecordRepository).batchCreate(anyList());
        verify(purseApi).purseAdd(eq("CCR1"), eq(REPORTER), eq(PurseEnum.Type.BALANCE), eq(PurseEnum.AlterType.COMMISSION), same(GEN0_BALANCE));
        verify(purseApi).purseAdd(eq("CCR1"), eq(REPORTER), eq(PurseEnum.Type.CCI), eq(PurseEnum.AlterType.COMMISSION), same(GEN0_CCI));
        verify(purseApi).purseAdd(eq("CCR2"), eq(INVITER), eq(PurseEnum.Type.BALANCE), eq(PurseEnum.AlterType.COMMISSION), same(GEN1_BALANCE));
        verify(purseApi).purseAdd(eq("CCR2"), eq(INVITER), eq(PurseEnum.Type.CCI), eq(PurseEnum.AlterType.COMMISSION), same(GEN1_CCI));
        verify(cciCommissionRecordRepository).updateState(List.of(1L, 2L), CciActivityEnum.CommissionState.ENTERED);
        ArgumentCaptor<Money> balanceCaptor = ArgumentCaptor.forClass(Money.class);
        ArgumentCaptor<Money> cciCaptor = ArgumentCaptor.forClass(Money.class);
        verify(cciActivityOrderRelationDomain).updateCommissionTotal(eq(ORDER_ID), balanceCaptor.capture(), cciCaptor.capture());
        assertEquals(12.0, balanceCaptor.getValue().getAmount().doubleValue());
        assertEquals(3.0, cciCaptor.getValue().getAmount().doubleValue());
    }

    @Test
    @DisplayName("真实绑定场景-SETTLED 节点事件未到 (RECEIVED 到达): 快照节点不匹配跳过, 保持待入账")
    void settledNodeOrderShouldSkipMismatchedNodeEvent() {
        when(orderApi.commissionBase(ORDER_ID)).thenReturn(order(CciActivityEnum.SettleNode.SETTLED));

        int count = cciCommissionDomain.grantCommissionsForNode(ORDER_ID, CciActivityEnum.SettleNode.RECEIVED);

        assertEquals(0, count);
        verify(purseApi, never()).purseAdd(anyString(), any(), any(), any(), any());
        verify(cciCommissionRecordRepository, never()).updateState(anyList(), any());
    }

    // ---------- fixture ----------

    /**
     * 模拟 updateState 真实改行状态: fillCommissionTotal 重查记录按 ENTERED 过滤,
     * mock 默认不改 DTO 状态会导致回填恒 0
     */
    private void markEnteredMutates(List<CciCommissionRecordDTO> rows) {
        doAnswer(inv -> {
            List<Long> ids = inv.getArgument(0);
            rows.forEach(row -> {
                if (ids.contains(row.getId())) {
                    row.setState(CciActivityEnum.CommissionState.ENTERED);
                }
            });
            return ids.size();
        }).when(cciCommissionRecordRepository).updateState(anyList(), eq(CciActivityEnum.CommissionState.ENTERED));
    }

    private CciCommissionOrderDTO order(CciActivityEnum.SettleNode settleNode) {
        CciCommissionOrderDTO order = new CciCommissionOrderDTO();
        order.setOrderId(ORDER_ID);
        order.setOrderNo(ORDER_NO);
        order.setReporterAccountId(REPORTER);
        order.setPayAmount(PAY_AMOUNT);
        order.setGoodsAmount(GOODS_AMOUNT);
        order.setActivityId(ACTIVITY_ID);
        order.setSettleNode(settleNode);
        return order;
    }

    /** gen0 佣金 10% + CCI 固定 2 个, gen1 佣金 5% + CCI 固定 1 个 (对齐活动 awards 口径) */
    private CciActivityAggregateDTO aggregate() {
        CciActivityAwardDTO gen0 = award(0, "10");
        gen0.setCciAmount(Money.of("2"));
        CciActivityAwardDTO gen1 = award(1, "5");
        gen1.setCciAmount(Money.of("1"));
        CciActivityAggregateDTO aggregate = new CciActivityAggregateDTO();
        aggregate.setAwards(List.of(gen0, gen1));
        return aggregate;
    }

    private CciActivityAwardDTO award(int generation, String rate) {
        CciActivityAwardDTO award = new CciActivityAwardDTO();
        award.setGeneration(generation);
        award.setAwardName("gen" + generation + "奖");
        award.setCommissionRate(rate == null ? null : new BigDecimal(rate));
        return award;
    }

    /** 落库后的持久化行 (模拟 @BusinessCode 生成记录编号 + 主键回读) */
    private List<CciCommissionRecordDTO> persistedRecords() {
        return List.of(
                record(1L, "CCR1", 0, REPORTER, GEN0_BALANCE, GEN0_CCI),
                record(2L, "CCR2", 1, INVITER, GEN1_BALANCE, GEN1_CCI));
    }

    private CciCommissionRecordDTO record(Long id, String recordNo, int generation, Long benefitAccountId,
                                          Money balanceAmount, Money cciAmount) {
        CciCommissionRecordDTO record = new CciCommissionRecordDTO();
        record.setId(id);
        record.setRecordNo(recordNo);
        record.setOrderId(ORDER_ID);
        record.setOrderNo(ORDER_NO);
        record.setActivityId(ACTIVITY_ID);
        record.setBenefitAccountId(benefitAccountId);
        record.setReporterAccountId(REPORTER);
        record.setGeneration(generation);
        record.setBalanceAmount(balanceAmount);
        record.setCciAmount(cciAmount);
        record.setState(CciActivityEnum.CommissionState.WAIT_ENTRY);
        return record;
    }

    /** 断言建记录落库内容: 归属人按邀请树取向, 金额按商品金额百分比折算, 状态待入账 */
    private void assertBuiltRecords() {
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<CciCommissionRecordDTO>> captor =
                ArgumentCaptor.forClass((Class<List<CciCommissionRecordDTO>>) (Class<?>) List.class);
        verify(cciCommissionRecordRepository).batchCreate(captor.capture());
        List<CciCommissionRecordDTO> built = captor.getValue();
        assertEquals(2, built.size());
        // gen0 = 下单人本人 841333562827845, 10% × 商品金额 80 = 8 元
        CciCommissionRecordDTO r0 = built.get(0);
        assertEquals(0, r0.getGeneration());
        assertEquals(REPORTER, r0.getBenefitAccountId());
        assertEquals(ACTIVITY_ID, r0.getActivityId());
        assertEquals(8.0, r0.getBalanceAmount().getAmount().doubleValue());
        assertEquals(2.0, r0.getCciAmount().getAmount().doubleValue());
        // gen1 = 直接邀请人 842100139267589, 5% × 商品金额 80 = 4 元
        CciCommissionRecordDTO r1 = built.get(1);
        assertEquals(1, r1.getGeneration());
        assertEquals(INVITER, r1.getBenefitAccountId());
        assertEquals(4.0, r1.getBalanceAmount().getAmount().doubleValue());
        assertEquals(1.0, r1.getCciAmount().getAmount().doubleValue());
        // 全量落库为待入账 (待结算)
        assertEquals(CciActivityEnum.CommissionState.WAIT_ENTRY, r0.getState());
        assertEquals(CciActivityEnum.CommissionState.WAIT_ENTRY, r1.getState());
    }
}
