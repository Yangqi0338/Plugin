package com.newzkl.platform.plugin.activity.domain.service.impl;

import com.newzkl.platform.base.biz.market.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.order.model.enums.OrderTypeEnum;
import com.newzkl.platform.plugin.activity.domain.adapt.api.OrderApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.PurseApi;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciCommissionRecordRepository;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityDomain;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityOrderRelationDomain;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityAggregateDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityAwardDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciCommissionOrderDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciCommissionRecordDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityOrderRelationDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciRefundFlags;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.same;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CCI 分佣领域服务测试
 *
 * <p>覆盖祖先链解析与分佣发放编排 (建记录/入账/置已入账/回填) 的幂等与补偿语义;
 * Money 无自定义 equals, 金额断言用 same() 或 getAmount().doubleValue()</p>
 */
@ExtendWith(MockitoExtension.class)
class CciCommissionDomainImplTest {

    private static final String ORDER_NO = "GO20261125001";
    private static final Long REPORTER = 9000L;

    /** 各代际记录金额实例 (记录行与 verify 共用同一实例) */
    private static final Money GEN0_BALANCE = Money.of("10.00");
    private static final Money GEN0_CCI = Money.of("2.00");
    private static final Money GEN1_BALANCE = Money.of("5.00");
    private static final Money GEN1_CCI = Money.of("1.00");
    private static final Money GEN2_BALANCE = Money.of("3.00");
    private static final Money GEN3_BALANCE = Money.of("2.00");
    private static final Money GEN4_BALANCE = Money.of("1.00");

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

    // ---------- parseAncestorIds ----------

    @Test
    @DisplayName("pidList 满 4 代: 剔除根哨兵 0, 取链尾 4 段倒序, 首项为直接上级")
    void parseAncestorIdsFullChain() {
        List<Long> result = CciCommissionDomainImpl.parseAncestorIds("'0,100,200,300,400,500,'");
        assertEquals(List.of(500L, 400L, 300L, 200L), result);
    }

    @Test
    @DisplayName("pidList 不足 4 代: 返回全部祖先倒序, 链缺几代给几代")
    void parseAncestorIdsShortChain() {
        assertEquals(List.of(300L, 200L, 100L), CciCommissionDomainImpl.parseAncestorIds("0,100,200,300,"));
        assertEquals(List.of(300L), CciCommissionDomainImpl.parseAncestorIds("0,300,"));
    }

    @Test
    @DisplayName("pidList 空/脏数据: 跳过空段与非数字段 (含 'null' 脏段), 仅根哨兵返回空集")
    void parseAncestorIdsDirtyOrNull() {
        assertTrue(CciCommissionDomainImpl.parseAncestorIds(null).isEmpty());
        assertTrue(CciCommissionDomainImpl.parseAncestorIds("  ").isEmpty());
        assertTrue(CciCommissionDomainImpl.parseAncestorIds("'0,'").isEmpty());
        assertEquals(List.of(200L), CciCommissionDomainImpl.parseAncestorIds("'0,null,200,abc,,"));
        assertEquals(List.of(100L), CciCommissionDomainImpl.parseAncestorIds("'null,0,100,'"));
    }

    // ---------- grantCommissions ----------

    /** 满 4 代树链, 深度升序 (1=直接邀请人 500, 4=最上代 200) */
    private static final List<Long> FULL_CHAIN = List.of(500L, 400L, 300L, 200L);

    @Test
    @DisplayName("树链满 4 代发放: 建 5 条记录, 逐条双账户入账, 全部置已入账, 回填已入账总额")
    void grantCommissionsShouldBuildCreditAndFill() {
        when(orderApi.commissionBase(99L)).thenReturn(order(Money.of("100")));
        when(accountApi.ancestorChain(REPORTER, CciCommissionDomainImpl.MAX_GENERATION)).thenReturn(FULL_CHAIN);
        when(cciActivityDomain.detailAggregate(10L)).thenReturn(aggregate(
                award(0, "10", "2"),
                award(1, "5", "1"),
                award(2, "3", null),
                award(3, "2", null),
                award(4, "1", null)));
        List<CciCommissionRecordDTO> persisted = List.of(
                record(1L, "CCR1", 0, 9000L, GEN0_BALANCE, GEN0_CCI, CciActivityEnum.CommissionState.WAIT_ENTRY),
                record(2L, "CCR2", 1, 500L, GEN1_BALANCE, GEN1_CCI, CciActivityEnum.CommissionState.WAIT_ENTRY),
                record(3L, "CCR3", 2, 400L, GEN2_BALANCE, null, CciActivityEnum.CommissionState.WAIT_ENTRY),
                record(4L, "CCR4", 3, 300L, GEN3_BALANCE, null, CciActivityEnum.CommissionState.WAIT_ENTRY),
                record(5L, "CCR5", 4, 200L, GEN4_BALANCE, null, CciActivityEnum.CommissionState.WAIT_ENTRY));
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(List.of(), persisted);
        when(cciCommissionRecordRepository.batchCreate(anyList())).thenReturn(5);
        markEnteredMutates(persisted);

        int count = cciCommissionDomain.grantCommissions(99L);

        assertEquals(5, count);
        verify(cciCommissionRecordRepository).batchCreate(anyList());
        // 入账: gen0/gen1 双账户, gen2-4 仅余额
        verify(purseApi).purseAdd(eq("CCR1"), eq(9000L), eq(PurseEnum.Type.BALANCE), eq(PurseEnum.AlterType.COMMISSION), same(GEN0_BALANCE));
        verify(purseApi).purseAdd(eq("CCR1"), eq(9000L), eq(PurseEnum.Type.CCI), eq(PurseEnum.AlterType.COMMISSION), same(GEN0_CCI));
        verify(purseApi).purseAdd(eq("CCR2"), eq(500L), eq(PurseEnum.Type.BALANCE), eq(PurseEnum.AlterType.COMMISSION), same(GEN1_BALANCE));
        verify(purseApi).purseAdd(eq("CCR2"), eq(500L), eq(PurseEnum.Type.CCI), eq(PurseEnum.AlterType.COMMISSION), same(GEN1_CCI));
        verify(purseApi).purseAdd(eq("CCR3"), eq(400L), eq(PurseEnum.Type.BALANCE), eq(PurseEnum.AlterType.COMMISSION), same(GEN2_BALANCE));
        verify(purseApi).purseAdd(eq("CCR5"), eq(200L), eq(PurseEnum.Type.BALANCE), eq(PurseEnum.AlterType.COMMISSION), same(GEN4_BALANCE));
        verify(cciCommissionRecordRepository).updateState(List.of(1L, 2L, 3L, 4L, 5L), CciActivityEnum.CommissionState.ENTERED);
        ArgumentCaptor<Money> balanceCaptor = ArgumentCaptor.forClass(Money.class);
        ArgumentCaptor<Money> cciCaptor = ArgumentCaptor.forClass(Money.class);
        // 已入账口径回填关联表: 余额 10+5+3+2+1=21, CCI 2+1=3
        verify(cciActivityOrderRelationDomain).updateCommissionTotal(eq(99L), balanceCaptor.capture(), cciCaptor.capture());
        assertEquals(21.0, balanceCaptor.getValue().getAmount().doubleValue());
        assertEquals(3.0, cciCaptor.getValue().getAmount().doubleValue());
    }

    @Test
    @DisplayName("普通单 (ext_column1=1): ACK 跳过, 不建记录不入账不回填不绑定")
    void grantCommissionsShouldSkipPlainOrder() {
        CciCommissionOrderDTO order = order(Money.of("100"));
        order.setExtColumn1(OrderTypeEnum.NORMAL.getCode());
        order.setActivityId(null);
        when(orderApi.commissionBase(99L)).thenReturn(order);
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(List.of());

        assertEquals(0, cciCommissionDomain.grantCommissions(99L));

        verify(cciCommissionRecordRepository, never()).batchCreate(anyList());
        verify(accountApi, never()).ancestorChain(eq(REPORTER), anyInt());
        verify(purseApi, never()).purseAdd(anyString(), any(), any(), any(), any());
        verify(cciActivityOrderRelationDomain, never()).updateCommissionTotal(any(), any(), any());
        verify(cciActivityOrderRelationDomain, never()).bind(any());
    }

    @Test
    @DisplayName("脏数据防御 (ext_column1=普通单 但 activityId 非空): 不触发活动订单绑定")
    void bindOrderActivityShouldSkipWhenTypeNotActivityEvenWithActivityId() {
        CciCommissionOrderDTO order = order(Money.of("100"));
        order.setExtColumn1(OrderTypeEnum.NORMAL.getCode());
        order.setActivityId(10L);
        when(orderApi.commissionBase(99L)).thenReturn(order);
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(List.of());

        assertEquals(0, cciCommissionDomain.grantCommissions(99L));

        verify(cciActivityOrderRelationDomain, never()).bind(any());
    }

    @Test
    @DisplayName("支付成功事件绑定: 活动单落关联表, 快照取活动配置现查 (单一权威, 两条支付路径收敛)")
    void grantCommissionsShouldBindOrderActivityOnPayEvent() {
        CciCommissionOrderDTO order = order(Money.of("100"));
        order.setOrderId(99L);
        when(orderApi.commissionBase(99L)).thenReturn(order);
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(List.of());
        when(cciActivityDomain.detailAggregate(10L)).thenReturn(aggregateWithSnapshot());

        assertEquals(0, cciCommissionDomain.grantCommissions(99L));

        ArgumentCaptor<CciActivityOrderRelationDTO> captor = ArgumentCaptor.forClass(CciActivityOrderRelationDTO.class);
        verify(cciActivityOrderRelationDomain).bind(captor.capture());
        assertEquals(99L, captor.getValue().getOrderId());
        assertEquals(10L, captor.getValue().getActivityId());
        // 下单人与支付口径金额快照落关联表 (真源在订单表, 追溯/查询用)
        assertEquals(REPORTER, captor.getValue().getReporterAccountId());
        assertEquals(100.0, captor.getValue().getPayAmount().getAmount().doubleValue());
        assertEquals(40.0, captor.getValue().getBalancePayAmount().getAmount().doubleValue());
        assertEquals(6.0, captor.getValue().getCciPayAmount().getAmount().doubleValue());
        // 活动编号随绑定落关联表 (原订单 activity_no 列迁出, Base 建单链不再落)
        assertEquals("CCA20261125001", captor.getValue().getActivityNo());
        assertEquals(CciActivityEnum.SettleNode.RECEIVED, captor.getValue().getSettleNode());
        assertEquals(List.of(CciActivityEnum.RefundFlag.NO_CANCEL), captor.getValue().getRefundLimitList());
    }

    @Test
    @DisplayName("支付成功事件绑定: 活动聚合缺失 (活动已删) 绑空快照行, 仅落 orderId/activityId")
    void grantCommissionsShouldBindEmptySnapshotWhenAggregateMissing() {
        CciCommissionOrderDTO order = order(Money.of("100"));
        order.setOrderId(99L);
        when(orderApi.commissionBase(99L)).thenReturn(order);
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(List.of());
        when(cciActivityDomain.detailAggregate(10L)).thenReturn(null);

        assertEquals(0, cciCommissionDomain.grantCommissions(99L));

        ArgumentCaptor<CciActivityOrderRelationDTO> captor = ArgumentCaptor.forClass(CciActivityOrderRelationDTO.class);
        verify(cciActivityOrderRelationDomain).bind(captor.capture());
        assertEquals(99L, captor.getValue().getOrderId());
        assertEquals(10L, captor.getValue().getActivityId());
        assertNull(captor.getValue().getActivityNo());
        assertNull(captor.getValue().getSettleNode());
        assertNull(captor.getValue().getRefundLimitList());
    }

    @Test
    @DisplayName("节点事件 (grantCommissionsForNode): 不触发绑定, 绑定仅属支付成功事件")
    void grantForNodeShouldNotBind() {
        CciCommissionOrderDTO order = order(Money.of("100"));
        order.setSettleNode(CciActivityEnum.SettleNode.RECEIVED);
        when(orderApi.commissionBase(99L)).thenReturn(order);
        List<CciCommissionRecordDTO> existing = List.of(
                record(1L, "CCR1", 0, 9000L, GEN0_BALANCE, GEN0_CCI, CciActivityEnum.CommissionState.ENTERED),
                record(2L, "CCR2", 1, 500L, GEN1_BALANCE, null, CciActivityEnum.CommissionState.WAIT_ENTRY));
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(existing);

        int count = cciCommissionDomain.grantCommissionsForNode(99L, CciActivityEnum.SettleNode.RECEIVED);

        assertEquals(2, count);
        verify(cciActivityOrderRelationDomain, never()).bind(any());
    }

    @Test
    @DisplayName("订单不存在: 静默跳过返回 0")
    void grantCommissionsShouldSkipMissingOrder() {
        when(orderApi.commissionBase(99L)).thenReturn(null);
        assertEquals(0, cciCommissionDomain.grantCommissions(99L));
        verify(cciCommissionRecordRepository, never()).listByOrderNo(anyString());
    }

    @Test
    @DisplayName("记录已存在 (首建成功入账中断的重试): 续发不重建, 跳过已入账行")
    void grantCommissionsShouldResumeExistingRecords() {
        // 行1 已入账 (续发跳过), 行2 待入账 (补偿续发)
        List<CciCommissionRecordDTO> existing = List.of(
                record(1L, "CCR1", 0, 9000L, GEN0_BALANCE, GEN0_CCI, CciActivityEnum.CommissionState.ENTERED),
                record(2L, "CCR2", 1, 500L, GEN1_BALANCE, null, CciActivityEnum.CommissionState.WAIT_ENTRY));
        when(orderApi.commissionBase(99L)).thenReturn(order(Money.of("100")));
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(existing);

        int count = cciCommissionDomain.grantCommissions(99L);

        assertEquals(2, count);
        verify(cciCommissionRecordRepository, never()).batchCreate(anyList());
        verify(accountApi, never()).ancestorChain(eq(REPORTER), anyInt());
        verify(purseApi).purseAdd(eq("CCR2"), eq(500L), eq(PurseEnum.Type.BALANCE), eq(PurseEnum.AlterType.COMMISSION), same(GEN1_BALANCE));
        verify(purseApi, never()).purseAdd(eq("CCR1"), eq(9000L), eq(PurseEnum.Type.BALANCE), eq(PurseEnum.AlterType.COMMISSION), same(GEN0_BALANCE));
        verify(cciCommissionRecordRepository).updateState(List.of(2L), CciActivityEnum.CommissionState.ENTERED);
        // 已入账口径回填: 仅 ENTERED 行
        ArgumentCaptor<Money> balanceCaptor = ArgumentCaptor.forClass(Money.class);
        verify(cciActivityOrderRelationDomain).updateCommissionTotal(eq(99L), balanceCaptor.capture(), any());
        assertEquals(10.0, balanceCaptor.getValue().getAmount().doubleValue());
    }

    @Test
    @DisplayName("入账失败整笔回滚: 异常上抛, 不置态不回填, 后续行不再尝试 (全部成功才算成功)")
    void grantCommissionsShouldRollBackOnCreditFailure() {
        List<CciCommissionRecordDTO> existing = List.of(
                record(1L, "CCR1", 0, 9000L, GEN0_BALANCE, null, CciActivityEnum.CommissionState.WAIT_ENTRY),
                record(2L, "CCR2", 1, 500L, GEN1_BALANCE, null, CciActivityEnum.CommissionState.WAIT_ENTRY));
        when(orderApi.commissionBase(99L)).thenReturn(order(Money.of("100")));
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(existing);
        doThrow(new RuntimeException("钱包不可用")).when(purseApi)
                .purseAdd(eq("CCR1"), eq(9000L), eq(PurseEnum.Type.BALANCE), eq(PurseEnum.AlterType.COMMISSION), same(GEN0_BALANCE));

        assertThrows(RuntimeException.class, () -> cciCommissionDomain.grantCommissions(99L));

        // 行1 余额入账失败即终止: 不置态不回填, 行2 不再入账; 事务回滚后重试按 bizNo 幂等续跑
        verify(cciCommissionRecordRepository, never()).updateState(anyList(), any());
        verify(cciActivityOrderRelationDomain, never()).updateCommissionTotal(any(), any(), any());
        verify(purseApi, never()).purseAdd(eq("CCR2"), anyLong(), any(), any(), any());
    }

    @Test
    @DisplayName("奖励金额全 0: 不落记录直接返回")
    void grantCommissionsShouldSkipZeroAwards() {
        when(orderApi.commissionBase(99L)).thenReturn(order(Money.of("100")));
        when(accountApi.ancestorChain(REPORTER, CciCommissionDomainImpl.MAX_GENERATION)).thenReturn(List.of(500L));
        when(cciActivityDomain.detailAggregate(10L)).thenReturn(aggregate(
                award(0, null, null),
                award(1, "0", "0.00")));
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(List.of());

        assertEquals(0, cciCommissionDomain.grantCommissions(99L));

        verify(cciCommissionRecordRepository, never()).batchCreate(anyList());
        verify(purseApi, never()).purseAdd(anyString(), any(), any(), any(), any());
        verify(cciActivityOrderRelationDomain, never()).updateCommissionTotal(any(), any(), any());
    }

    @Test
    @DisplayName("商品金额为空 (存量单): % 奖励按 0 计不落记录, 佣金 FIXED 奖项照常发放")
    void grantCommissionsShouldSkipPercentWhenGoodsAmountNull() {
        CciCommissionOrderDTO order = order(Money.of("100"));
        order.setGoodsAmount(null);
        when(orderApi.commissionBase(99L)).thenReturn(order);
        when(accountApi.ancestorChain(REPORTER, CciCommissionDomainImpl.MAX_GENERATION)).thenReturn(List.of(500L));
        when(cciActivityDomain.detailAggregate(10L)).thenReturn(aggregate(
                award(0, "10", null),
                fixedCommissionAward(1, "8")));
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(List.of());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<CciCommissionRecordDTO>> captor =
                ArgumentCaptor.forClass((Class<List<CciCommissionRecordDTO>>) (Class<?>) List.class);
        when(cciCommissionRecordRepository.batchCreate(anyList())).thenReturn(1);

        cciCommissionDomain.grantCommissions(99L);

        verify(cciCommissionRecordRepository).batchCreate(captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals(1, captor.getValue().get(0).getGeneration());
        // gen1 佣金 FIXED 8 元直接发放, 不受商品金额缺失影响
        assertEquals(8.0, captor.getValue().get(0).getBalanceAmount().getAmount().doubleValue());
    }

    @Test
    @DisplayName("商品金额为 0: % 奖励按 0 计不落记录, 佣金 FIXED 奖项照常发放")
    void grantCommissionsShouldSkipPercentWhenGoodsAmountZero() {
        CciCommissionOrderDTO order = order(Money.of("100"));
        order.setGoodsAmount(Money.ZERO);
        when(orderApi.commissionBase(99L)).thenReturn(order);
        when(accountApi.ancestorChain(REPORTER, CciCommissionDomainImpl.MAX_GENERATION)).thenReturn(List.of(500L));
        when(cciActivityDomain.detailAggregate(10L)).thenReturn(aggregate(
                award(0, "10", null),
                fixedCommissionAward(1, "8")));
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(List.of());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<CciCommissionRecordDTO>> captor =
                ArgumentCaptor.forClass((Class<List<CciCommissionRecordDTO>>) (Class<?>) List.class);
        when(cciCommissionRecordRepository.batchCreate(anyList())).thenReturn(1);

        cciCommissionDomain.grantCommissions(99L);

        verify(cciCommissionRecordRepository).batchCreate(captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals(1, captor.getValue().get(0).getGeneration());
        assertEquals(8.0, captor.getValue().get(0).getBalanceAmount().getAmount().doubleValue());
    }

    @Test
    @DisplayName("非 PAY_FINISH 配置: 支付完成只建 WAIT_ENTRY 记录挂账, 不入账不置态不回填")
    void grantCommissionsShouldBuildOnlyWhenSnapshotNotPayFinish() {
        CciCommissionOrderDTO order = order(Money.of("100"));
        order.setSettleNode(CciActivityEnum.SettleNode.RECEIVED);
        when(orderApi.commissionBase(99L)).thenReturn(order);
        when(accountApi.ancestorChain(REPORTER, CciCommissionDomainImpl.MAX_GENERATION)).thenReturn(FULL_CHAIN);
        when(cciActivityDomain.detailAggregate(10L)).thenReturn(aggregate(
                award(0, "10", "2"),
                award(1, "5", "1")));
        List<CciCommissionRecordDTO> persisted = List.of(
                record(1L, "CCR1", 0, 9000L, GEN0_BALANCE, GEN0_CCI, CciActivityEnum.CommissionState.WAIT_ENTRY),
                record(2L, "CCR2", 1, 500L, GEN1_BALANCE, GEN1_CCI, CciActivityEnum.CommissionState.WAIT_ENTRY));
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(List.of(), persisted);
        when(cciCommissionRecordRepository.batchCreate(anyList())).thenReturn(2);

        int count = cciCommissionDomain.grantCommissions(99L);

        assertEquals(2, count);
        verify(cciCommissionRecordRepository).batchCreate(anyList());
        verify(purseApi, never()).purseAdd(anyString(), any(), any(), any(), any());
        verify(cciCommissionRecordRepository, never()).updateState(anyList(), any());
        verify(cciActivityOrderRelationDomain, never()).updateCommissionTotal(any(), any(), any());
    }

    @Test
    @DisplayName("单位口径: 佣金 FIXED 取配置金额, CCI PERCENT 按商品金额折算, 记录行落单位")
    void grantCommissionsShouldHonorAwardUnits() {
        when(orderApi.commissionBase(99L)).thenReturn(order(Money.of("100")));
        when(accountApi.ancestorChain(REPORTER, CciCommissionDomainImpl.MAX_GENERATION)).thenReturn(List.of(500L));
        CciActivityAwardDTO gen0 = award(0, "20", null);
        gen0.setCommissionUnit(CciActivityEnum.AwardUnit.FIXED);
        gen0.setCciRate(new BigDecimal("10"));
        gen0.setCciUnit(CciActivityEnum.AwardUnit.PERCENT);
        when(cciActivityDomain.detailAggregate(10L)).thenReturn(aggregate(gen0, award(1, "5", "1")));
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(List.of());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<CciCommissionRecordDTO>> captor =
                ArgumentCaptor.forClass((Class<List<CciCommissionRecordDTO>>) (Class<?>) List.class);
        when(cciCommissionRecordRepository.batchCreate(anyList())).thenReturn(2);

        cciCommissionDomain.grantCommissions(99L);

        verify(cciCommissionRecordRepository).batchCreate(captor.capture());
        // gen0: 佣金 FIXED 20 元直接发放, CCI PERCENT 10% × 商品金额 80 = 8 个; 单位随配置落记录行
        CciCommissionRecordDTO r0 = captor.getValue().get(0);
        assertEquals(20.0, r0.getBalanceAmount().getAmount().doubleValue());
        assertEquals(8.0, r0.getCciAmount().getAmount().doubleValue());
        assertEquals(CciActivityEnum.AwardUnit.FIXED, r0.getCommissionUnit());
        assertEquals(CciActivityEnum.AwardUnit.PERCENT, r0.getCciUnit());
        // gen1: 佣金 PERCENT 5% × 商品金额 80 = 4, CCI FIXED 1 个
        CciCommissionRecordDTO r1 = captor.getValue().get(1);
        assertEquals(4.0, r1.getBalanceAmount().getAmount().doubleValue());
        assertEquals(1.0, r1.getCciAmount().getAmount().doubleValue());
        assertEquals(CciActivityEnum.AwardUnit.PERCENT, r1.getCommissionUnit());
        assertEquals(CciActivityEnum.AwardUnit.FIXED, r1.getCciUnit());
    }

    @Test
    @DisplayName("单位缺省 (存量数据): 佣金按 PERCENT × 商品金额折算, CCI 取固定个数")
    void grantCommissionsShouldFallBackLegacyUnits() {
        when(orderApi.commissionBase(99L)).thenReturn(order(Money.of("100")));
        when(accountApi.ancestorChain(REPORTER, CciCommissionDomainImpl.MAX_GENERATION)).thenReturn(List.of(500L));
        when(cciActivityDomain.detailAggregate(10L)).thenReturn(aggregate(award(0, "10", "2")));
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(List.of());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<CciCommissionRecordDTO>> captor =
                ArgumentCaptor.forClass((Class<List<CciCommissionRecordDTO>>) (Class<?>) List.class);
        when(cciCommissionRecordRepository.batchCreate(anyList())).thenReturn(1);

        cciCommissionDomain.grantCommissions(99L);

        verify(cciCommissionRecordRepository).batchCreate(captor.capture());
        CciCommissionRecordDTO r0 = captor.getValue().get(0);
        // 佣金 PERCENT 10% × 商品金额 80 = 8, CCI FIXED 2 个
        assertEquals(8.0, r0.getBalanceAmount().getAmount().doubleValue());
        assertEquals(2.0, r0.getCciAmount().getAmount().doubleValue());
        assertEquals(CciActivityEnum.AwardUnit.PERCENT, r0.getCommissionUnit());
        assertEquals(CciActivityEnum.AwardUnit.FIXED, r0.getCciUnit());
    }

    @Test
    @DisplayName("无树账号 (存量口径): 链为空只有 generation 0 发放, 1-4 代跳过")
    void grantCommissionsNoChainOnlyGenerationZero() {
        when(orderApi.commissionBase(99L)).thenReturn(order(Money.of("100")));
        when(accountApi.ancestorChain(REPORTER, CciCommissionDomainImpl.MAX_GENERATION)).thenReturn(List.of());
        when(cciActivityDomain.detailAggregate(10L)).thenReturn(aggregate(
                award(0, "10", "2"),
                award(1, "5", "1")));
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(List.of());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<CciCommissionRecordDTO>> captor =
                ArgumentCaptor.forClass((Class<List<CciCommissionRecordDTO>>) (Class<?>) List.class);
        when(cciCommissionRecordRepository.batchCreate(anyList())).thenReturn(1);

        cciCommissionDomain.grantCommissions(99L);

        verify(cciCommissionRecordRepository).batchCreate(captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals(0, captor.getValue().get(0).getGeneration());
        assertEquals(9000L, captor.getValue().get(0).getBenefitAccountId());
    }

    @Test
    @DisplayName("树链不足 4 代: 缺几代跳几代, 只有链上代际发放")
    void grantCommissionsChainShorterSkipsMissingGenerations() {
        when(orderApi.commissionBase(99L)).thenReturn(order(Money.of("100")));
        when(accountApi.ancestorChain(REPORTER, CciCommissionDomainImpl.MAX_GENERATION)).thenReturn(List.of(500L));
        when(cciActivityDomain.detailAggregate(10L)).thenReturn(aggregate(
                award(0, "10", null),
                award(1, "5", null),
                award(2, "3", null),
                award(3, "2", null),
                award(4, "1", null)));
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(List.of());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<CciCommissionRecordDTO>> captor =
                ArgumentCaptor.forClass((Class<List<CciCommissionRecordDTO>>) (Class<?>) List.class);
        when(cciCommissionRecordRepository.batchCreate(anyList())).thenReturn(2);

        cciCommissionDomain.grantCommissions(99L);

        verify(cciCommissionRecordRepository).batchCreate(captor.capture());
        assertEquals(2, captor.getValue().size());
        assertEquals(List.of(0, 1), captor.getValue().stream().map(CciCommissionRecordDTO::getGeneration).toList());
        assertEquals(List.of(9000L, 500L), captor.getValue().stream().map(CciCommissionRecordDTO::getBenefitAccountId).toList());
    }

    // ---------- grantCommissionsForNode ----------

    @Test
    @DisplayName("快照节点与到达节点一致: 进入发放链路 (续发未入账行)")
    void grantForNodeShouldGrantWhenNodeMatchSnapshot() {
        CciCommissionOrderDTO order = order(Money.of("100"));
        order.setSettleNode(CciActivityEnum.SettleNode.RECEIVED);
        when(orderApi.commissionBase(99L)).thenReturn(order);
        List<CciCommissionRecordDTO> existing = List.of(
                record(1L, "CCR1", 0, 9000L, GEN0_BALANCE, GEN0_CCI, CciActivityEnum.CommissionState.ENTERED),
                record(2L, "CCR2", 1, 500L, GEN1_BALANCE, null, CciActivityEnum.CommissionState.WAIT_ENTRY));
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(existing);

        int count = cciCommissionDomain.grantCommissionsForNode(99L, CciActivityEnum.SettleNode.RECEIVED);

        assertEquals(2, count);
        verify(purseApi).purseAdd(eq("CCR2"), eq(500L), eq(PurseEnum.Type.BALANCE), eq(PurseEnum.AlterType.COMMISSION), same(GEN1_BALANCE));
        verify(cciCommissionRecordRepository).updateState(List.of(2L), CciActivityEnum.CommissionState.ENTERED);
    }

    @Test
    @DisplayName("快照节点与到达节点不一致: 静默跳过, 不入账不建记录")
    void grantForNodeShouldSkipWhenNodeMismatch() {
        CciCommissionOrderDTO order = order(Money.of("100"));
        order.setSettleNode(CciActivityEnum.SettleNode.TRADE_FINISH);
        when(orderApi.commissionBase(99L)).thenReturn(order);

        assertEquals(0, cciCommissionDomain.grantCommissionsForNode(99L, CciActivityEnum.SettleNode.PAY_FINISH));

        verify(cciCommissionRecordRepository, never()).listByOrderNo(anyString());
        verify(purseApi, never()).purseAdd(anyString(), any(), any(), any(), any());
        verify(cciActivityOrderRelationDomain, never()).updateCommissionTotal(any(), any(), any());
    }

    @Test
    @DisplayName("节点匹配但记录缺失 (存量单/支付事件建记录失败): 兜底补建并当场入账")
    void grantForNodeShouldBuildMissingRecordsWhenNodeMatch() {
        CciCommissionOrderDTO order = order(Money.of("100"));
        order.setSettleNode(CciActivityEnum.SettleNode.RECEIVED);
        when(orderApi.commissionBase(99L)).thenReturn(order);
        when(accountApi.ancestorChain(REPORTER, CciCommissionDomainImpl.MAX_GENERATION)).thenReturn(FULL_CHAIN);
        when(cciActivityDomain.detailAggregate(10L)).thenReturn(aggregate(
                award(0, "10", "2"),
                award(1, "5", "1")));
        List<CciCommissionRecordDTO> persisted = List.of(
                record(1L, "CCR1", 0, 9000L, GEN0_BALANCE, GEN0_CCI, CciActivityEnum.CommissionState.WAIT_ENTRY),
                record(2L, "CCR2", 1, 500L, GEN1_BALANCE, GEN1_CCI, CciActivityEnum.CommissionState.WAIT_ENTRY));
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(List.of(), persisted);
        when(cciCommissionRecordRepository.batchCreate(anyList())).thenReturn(2);
        markEnteredMutates(persisted);

        int count = cciCommissionDomain.grantCommissionsForNode(99L, CciActivityEnum.SettleNode.RECEIVED);

        assertEquals(2, count);
        verify(cciCommissionRecordRepository).batchCreate(anyList());
        verify(purseApi).purseAdd(eq("CCR1"), eq(9000L), eq(PurseEnum.Type.BALANCE), eq(PurseEnum.AlterType.COMMISSION), same(GEN0_BALANCE));
        verify(purseApi).purseAdd(eq("CCR1"), eq(9000L), eq(PurseEnum.Type.CCI), eq(PurseEnum.AlterType.COMMISSION), same(GEN0_CCI));
        verify(purseApi).purseAdd(eq("CCR2"), eq(500L), eq(PurseEnum.Type.BALANCE), eq(PurseEnum.AlterType.COMMISSION), same(GEN1_BALANCE));
        verify(cciCommissionRecordRepository).updateState(List.of(1L, 2L), CciActivityEnum.CommissionState.ENTERED);
    }

    @Test
    @DisplayName("快照节点为空 (存量单): 按 PAY_FINISH 兜底与 PAY_FINISH 到达匹配, 进入发放链路")
    void grantForNodeShouldFallBackPayFinishWhenSnapshotNull() {
        when(orderApi.commissionBase(99L)).thenReturn(order(Money.of("100")));
        when(cciCommissionRecordRepository.listByOrderNo(ORDER_NO)).thenReturn(List.of());

        // 无奖励配置的普通活动单: 发放链路走到建记录前返回 0, 但已进入发放 (listByOrderNo 被调)
        assertEquals(0, cciCommissionDomain.grantCommissionsForNode(99L, CciActivityEnum.SettleNode.PAY_FINISH));

        verify(cciCommissionRecordRepository).listByOrderNo(ORDER_NO);
    }

    @Test
    @DisplayName("快照节点为空 (存量单) 与非 PAY_FINISH 节点不匹配: 跳过")
    void grantForNodeShouldSkipWhenSnapshotNullAndNodeNotPayFinish() {
        when(orderApi.commissionBase(99L)).thenReturn(order(Money.of("100")));

        assertEquals(0, cciCommissionDomain.grantCommissionsForNode(99L, CciActivityEnum.SettleNode.SETTLED));

        verify(cciCommissionRecordRepository, never()).listByOrderNo(anyString());
    }

    @Test
    @DisplayName("订单不存在或参数缺失: 静默跳过返回 0")
    void grantForNodeShouldSkipMissingOrderOrMissingArgs() {
        when(orderApi.commissionBase(99L)).thenReturn(null);
        assertEquals(0, cciCommissionDomain.grantCommissionsForNode(99L, CciActivityEnum.SettleNode.RECEIVED));

        assertEquals(0, cciCommissionDomain.grantCommissionsForNode(null, CciActivityEnum.SettleNode.RECEIVED));
        assertEquals(0, cciCommissionDomain.grantCommissionsForNode(99L, null));

        verify(cciCommissionRecordRepository, never()).listByOrderNo(anyString());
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

    private CciCommissionOrderDTO order(Money payAmount) {
        CciCommissionOrderDTO order = new CciCommissionOrderDTO();
        order.setOrderId(99L);
        order.setOrderNo(ORDER_NO);
        order.setReporterAccountId(REPORTER);
        // payAmount=100 与 goodsAmount=80 刻意区分: % 奖励折算基数断言只能命中商品金额口径
        order.setPayAmount(payAmount);
        order.setGoodsAmount(Money.of("80.00"));
        order.setBalancePayAmount(Money.of("40.00"));
        order.setCciPayAmount(Money.of("6.00"));
        order.setExtColumn1(OrderTypeEnum.ACTIVITY.getCode());
        order.setActivityId(10L);
        return order;
    }

    private CciActivityAggregateDTO aggregate(CciActivityAwardDTO... awards) {
        CciActivityAggregateDTO aggregate = new CciActivityAggregateDTO();
        aggregate.setAwards(List.of(awards));
        return aggregate;
    }

    /** 带活动配置快照的聚合 (结算节点 RECEIVED, 售后限制 NO_CANCEL) */
    private CciActivityAggregateDTO aggregateWithSnapshot() {
        CciActivityAggregateDTO aggregate = new CciActivityAggregateDTO();
        com.newzkl.platform.plugin.activity.model.dto.CciActivityDTO activity = new com.newzkl.platform.plugin.activity.model.dto.CciActivityDTO();
        activity.setActivityNo("CCA20261125001");
        activity.setSettleNode(CciActivityEnum.SettleNode.RECEIVED);
        CciRefundFlags flags = new CciRefundFlags();
        flags.setNoCancel(true);
        activity.setRefundFlags(flags);
        aggregate.setActivity(activity);
        return aggregate;
    }

    private CciActivityAwardDTO award(int generation, String rate, String cciAmount) {
        CciActivityAwardDTO award = new CciActivityAwardDTO();
        award.setGeneration(generation);
        award.setAwardName("gen" + generation + "奖");
        award.setCommissionRate(rate == null ? null : new BigDecimal(rate));
        award.setCciAmount(cciAmount == null ? null : Money.of(cciAmount));
        return award;
    }

    /** 佣金 FIXED 奖项 (固定元, 不随折算基数变) */
    private CciActivityAwardDTO fixedCommissionAward(int generation, String fixedAmount) {
        CciActivityAwardDTO award = award(generation, fixedAmount, null);
        award.setCommissionUnit(CciActivityEnum.AwardUnit.FIXED);
        return award;
    }

    private CciCommissionRecordDTO record(Long id, String recordNo, int generation, Long benefitAccountId,
                                          Money balanceAmount, Money cciAmount, CciActivityEnum.CommissionState state) {
        CciCommissionRecordDTO record = new CciCommissionRecordDTO();
        record.setId(id);
        record.setRecordNo(recordNo);
        record.setOrderId(99L);
        record.setOrderNo(ORDER_NO);
        record.setActivityId(10L);
        record.setBenefitAccountId(benefitAccountId);
        record.setReporterAccountId(REPORTER);
        record.setGeneration(generation);
        record.setBalanceAmount(balanceAmount);
        record.setCciAmount(cciAmount);
        record.setState(state);
        return record;
    }
}
