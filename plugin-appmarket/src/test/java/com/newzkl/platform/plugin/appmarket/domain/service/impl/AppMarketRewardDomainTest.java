package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.FissionEnum;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketAccountApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketStoreApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppOrderRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketRewardPlanRepository;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDetailConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderItemDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardPlanDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleRef;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardScopeConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRoleReward;
import com.newzkl.platform.plugin.appmarket.model.dto.CciRewardInstallment;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import org.junit.jupiter.api.BeforeEach;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 奖励结算与受益人解析测试
 *
 * <p>覆盖节点匹配与幂等、作用域拆分、金豆单笔、CCI 拆笔末笔差额、配置缺失零奖励推进,
 * 以及报单者/邀请链/店主/店主的直接上级角色解析</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("奖励结算与受益人解析")
class AppMarketRewardDomainTest {

    private static final LocalDateTime SETTLE_TIME = LocalDateTime.of(2026, 12, 4, 10, 0);
    private static final Long ORDER_ID = 7001L;
    private static final Long APP_ID = 300L;
    private static final Long MEMBER_ID = 1001L;
    private static final Long OWNER_ID = 2001L;
    private static final Long OWNER_PARENT_ID = 3001L;
    private static final Long STORE_ID = 1L;

    @Mock
    private AppMarketAppRepository appMarketAppRepository;
    @Mock
    private AppMarketAppOrderRepository appMarketAppOrderRepository;
    @Mock
    private AppMarketRewardPlanRepository appMarketRewardPlanRepository;
    @Mock
    private AppMarketAccountApi appMarketAccountApi;
    @Mock
    private AppMarketStoreApi appMarketStoreApi;

    @InjectMocks
    private AppMarketRewardDomainImpl appMarketRewardDomain;

    @BeforeEach
    void setUp() {
    }

    @Test
    @DisplayName("节点一致: 抢占状态并生成金豆与 CCI 拆笔计划")
    void settleByNode_nodeMatched_generatesPlans() {
        stubDefaultOrder(appConfig(List.of(scope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL,
                List.of(role(FissionEnum.Role.ORDER_USER, "5", "10")), "60", "40"))));

        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, SETTLE_TIME);

        assertEquals(3, plans.size());
        AppMarketRewardPlanDTO jindou = plans.get(0);
        assertEquals(AppMarketEnum.RewardKind.JINDOU, jindou.getRewardKind());
        assertAmount("5", jindou.getInstallmentAmount());
        assertAmount("5", jindou.getTotalAmount());
        assertEquals(1, jindou.getSeq());
        assertEquals(SETTLE_TIME, jindou.getDueTime());
        assertEquals(MEMBER_ID, jindou.getBenefitAccountId());
        assertEquals("AMR7001-300-2-0-1-1", jindou.getRecordNo());
        AppMarketRewardPlanDTO firstCci = plans.get(1);
        assertEquals(AppMarketEnum.RewardKind.CCI, firstCci.getRewardKind());
        assertEquals(1, firstCci.getSeq());
        assertAmount("6", firstCci.getInstallmentAmount());
        assertAmount("10", firstCci.getTotalAmount());
        assertEquals(SETTLE_TIME, firstCci.getDueTime());
        assertEquals("AMR7001-300-2-0-2-1", firstCci.getRecordNo());
        AppMarketRewardPlanDTO secondCci = plans.get(2);
        assertEquals(2, secondCci.getSeq());
        assertAmount("4", secondCci.getInstallmentAmount());
        assertNull(secondCci.getDueTime());
        assertEquals(new BigDecimal("40"), secondCci.getInstallmentRatio());
        assertEquals(2, secondCci.getRuleSnapshot().getCciRules().size());
        verify(appMarketAppOrderRepository).markSettled(11L);
        verify(appMarketRewardPlanRepository).saveBatch(plans);
    }

    @Test
    @DisplayName("事件早于应用订单: 仅记录错误, 不结算")
    void settleByNode_noAppOrder_skips() {
        when(appMarketAppOrderRepository.listPendingByOrderId(ORDER_ID)).thenReturn(List.of());
        when(appMarketAppOrderRepository.existsByOrderId(ORDER_ID)).thenReturn(false);

        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, SETTLE_TIME);

        assertTrue(plans.isEmpty());
        verify(appMarketAppOrderRepository, never()).markSettled(anyLong());
        verify(appMarketRewardPlanRepository, never()).saveBatch(anyList());
    }

    @Test
    @DisplayName("节点不一致: 不推进不生成计划")
    void settleByNode_nodeMismatch_skips() {
        AppMarketAppOrderDTO appOrder = order(AppMarketEnum.SettlementTime.TRADE_COMPLETED, item(9001L, "100"));
        when(appMarketAppOrderRepository.listPendingByOrderId(ORDER_ID)).thenReturn(List.of(appOrder));

        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, SETTLE_TIME);

        assertTrue(plans.isEmpty());
        verify(appMarketAppOrderRepository, never()).markSettled(anyLong());
        verify(appMarketRewardPlanRepository, never()).saveBatch(anyList());
    }

    @Test
    @DisplayName("重复事件: 已结算不重复生成计划")
    void settleByNode_alreadySettled_skips() {
        stubDefaultOrder(appConfig(List.of(scope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL,
                List.of(role(FissionEnum.Role.ORDER_USER, "5", "10")), "100"))));
        when(appMarketAppOrderRepository.markSettled(11L)).thenReturn(false);

        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, SETTLE_TIME);

        assertTrue(plans.isEmpty());
        verify(appMarketRewardPlanRepository, never()).saveBatch(anyList());
    }

    @Test
    @DisplayName("应用停用: 仍按支付时事实结算")
    void settleByNode_appDisabled_stillSettles() {
        AppMarketAppDTO app = appConfig(List.of(scope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL,
                List.of(role(FissionEnum.Role.ORDER_USER, "5", "0")), "100")));
        app.setStatus(CommonEnum.YesOrNo.NO);
        stubDefaultOrder(app);

        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, SETTLE_TIME);

        assertEquals(1, plans.size());
        verify(appMarketAppOrderRepository).markSettled(11L);
    }

    @Test
    @DisplayName("零比例: 照常推进结算但不产计划")
    void settleByNode_zeroRatios_noPlans() {
        stubDefaultOrder(appConfig(List.of(scope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL,
                List.of(role(FissionEnum.Role.ORDER_USER, "0", "0")), "100"))));

        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, SETTLE_TIME);

        assertTrue(plans.isEmpty());
        verify(appMarketAppOrderRepository).markSettled(11L);
        verify(appMarketRewardPlanRepository, never()).saveBatch(anyList());
    }

    @Test
    @DisplayName("配置缺失: 零奖励推进结算")
    void settleByNode_configMissing_claimsAndNoPlans() {
        AppMarketAppOrderDTO appOrder = order(AppMarketEnum.SettlementTime.RECEIVED, item(9001L, "100"));
        when(appMarketAppOrderRepository.listPendingByOrderId(ORDER_ID)).thenReturn(List.of(appOrder));
        when(appMarketAppOrderRepository.markSettled(11L)).thenReturn(true);
        when(appMarketAppRepository.get(APP_ID)).thenReturn(null);

        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, SETTLE_TIME);

        assertTrue(plans.isEmpty());
        verify(appMarketAppOrderRepository).markSettled(11L);
    }

    @Test
    @DisplayName("多应用独立: 仅节点一致的应用订单结算")
    void settleByNode_multiApp_independent() {
        AppMarketAppOrderDTO matched = order(AppMarketEnum.SettlementTime.RECEIVED, item(9001L, "100"));
        AppMarketAppOrderDTO other = order(AppMarketEnum.SettlementTime.SETTLED, item(9001L, "100"));
        other.setId(12L);
        other.setAppId(301L);
        when(appMarketAppOrderRepository.listPendingByOrderId(ORDER_ID)).thenReturn(List.of(matched, other));
        when(appMarketAppOrderRepository.markSettled(11L)).thenReturn(true);
        when(appMarketAppRepository.get(APP_ID)).thenReturn(appConfig(List.of(
                scope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL,
                        List.of(role(FissionEnum.Role.ORDER_USER, "5", "0")), "100"))));

        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, SETTLE_TIME);

        assertEquals(1, plans.size());
        verify(appMarketAppOrderRepository).markSettled(11L);
        verify(appMarketAppOrderRepository, never()).markSettled(12L);
    }

    @Test
    @DisplayName("CCI 末笔吃差额: 33.33/33.33/33.34 拆 1 元")
    void settleByNode_cciLastInstallmentTakesRemainder() {
        stubDefaultOrder(appConfig(List.of(scope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL,
                List.of(role(FissionEnum.Role.ORDER_USER, "0", "1")), "33.33", "33.33", "33.34"))));

        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, SETTLE_TIME);

        assertEquals(3, plans.size());
        assertAmount("0.33", plans.get(0).getInstallmentAmount());
        assertAmount("0.33", plans.get(1).getInstallmentAmount());
        assertAmount("0.34", plans.get(2).getInstallmentAmount());
        assertEquals(100L, plans.get(0).getInstallmentAmount().getCent()
                + plans.get(1).getInstallmentAmount().getCent()
                + plans.get(2).getInstallmentAmount().getCent());
    }

    @Test
    @DisplayName("订单级单作用域: 模板归门店所有商品作用域取整单金额")
    void settleByNode_templateScope_orderLevelSingleScope() {
        AppMarketAppOrderDTO appOrder = order(AppMarketEnum.SettlementTime.RECEIVED,
                item(9001L, "50"), item(9002L, "30"));
        when(appMarketAppOrderRepository.listPendingByOrderId(ORDER_ID)).thenReturn(List.of(appOrder));
        when(appMarketAppOrderRepository.markSettled(11L)).thenReturn(true);
        when(appMarketAppRepository.get(APP_ID)).thenReturn(appConfig(List.of(
                scope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL,
                        List.of(role(FissionEnum.Role.ORDER_USER, "10", "0")), "100"))));

        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, SETTLE_TIME);

        assertEquals(1, plans.size());
        assertEquals(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL, plans.get(0).getScopeType());
        assertAmount("80", plans.get(0).getBaseAmount());
        assertAmount("8", plans.get(0).getInstallmentAmount());
    }

    @Test
    @DisplayName("结算按应用订单奖励配置快照归属: 快照比例优先于当前配置")
    void settleByNode_scopeSnapshot_precedesCurrentConfig() {
        AppMarketAppOrderDTO appOrder = order(AppMarketEnum.SettlementTime.RECEIVED,
                item(9001L, "50"), item(9002L, "30"));
        appOrder.setScopeSnapshot(scope(AppMarketEnum.RewardScopeType.GOODS,
                List.of(role(FissionEnum.Role.ORDER_USER, "30", "0")), "100"));
        when(appMarketAppOrderRepository.listPendingByOrderId(ORDER_ID)).thenReturn(List.of(appOrder));
        when(appMarketAppOrderRepository.markSettled(11L)).thenReturn(true);
        when(appMarketAppRepository.get(APP_ID)).thenReturn(appConfig(List.of(
                scope(AppMarketEnum.RewardScopeType.GOODS,
                        List.of(role(FissionEnum.Role.ORDER_USER, "10", "0")), "100"),
                scope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL,
                        List.of(role(FissionEnum.Role.ORDER_USER, "20", "0")), "100"))));

        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, SETTLE_TIME);

        assertEquals(1, plans.size());
        assertEquals(AppMarketEnum.RewardScopeType.GOODS, plans.get(0).getScopeType());
        assertAmount("24", plans.get(0).getInstallmentAmount());
    }

    @Test
    @DisplayName("已有奖励配置快照: 当前配置缺失仍按快照结算")
    void settleByNode_scopeSnapshot_settlesWithoutCurrentConfig() {
        AppMarketAppOrderDTO appOrder = order(AppMarketEnum.SettlementTime.RECEIVED,
                item(9001L, "100"));
        appOrder.setScopeSnapshot(scope(AppMarketEnum.RewardScopeType.GOODS,
                List.of(role(FissionEnum.Role.ORDER_USER, "10", "0")), "100"));
        when(appMarketAppOrderRepository.listPendingByOrderId(ORDER_ID)).thenReturn(List.of(appOrder));
        when(appMarketAppOrderRepository.markSettled(11L)).thenReturn(true);
        when(appMarketAppRepository.get(APP_ID)).thenReturn(null);

        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, SETTLE_TIME);

        assertEquals(1, plans.size());
        assertAmount("10", plans.get(0).getInstallmentAmount());
    }

    @Test
    @DisplayName("历史订单无作用域快照: 按应用配置解析")
    void settleByNode_noSnapshot_fallbackConfigScope() {
        AppMarketAppOrderDTO appOrder = order(AppMarketEnum.SettlementTime.RECEIVED,
                item(9001L, "50"), item(9002L, "30"));
        when(appMarketAppOrderRepository.listPendingByOrderId(ORDER_ID)).thenReturn(List.of(appOrder));
        when(appMarketAppOrderRepository.markSettled(11L)).thenReturn(true);
        when(appMarketAppRepository.get(APP_ID)).thenReturn(appConfig(List.of(
                scope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL,
                        List.of(role(FissionEnum.Role.ORDER_USER, "20", "0")), "100"),
                scope(AppMarketEnum.RewardScopeType.GOODS,
                        List.of(role(FissionEnum.Role.ORDER_USER, "10", "0")), "100"))));

        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, SETTLE_TIME);

        assertEquals(1, plans.size());
        assertEquals(AppMarketEnum.RewardScopeType.GOODS, plans.get(0).getScopeType());
        assertAmount("8", plans.get(0).getInstallmentAmount());
    }

    @Test
    @DisplayName("归属作用域未配置角色奖励: 零奖励推进结算")
    void settleByNode_scopeRewardsMissing_noPlans() {
        AppMarketAppOrderDTO appOrder = order(AppMarketEnum.SettlementTime.RECEIVED, item(9001L, "50"));
        when(appMarketAppOrderRepository.listPendingByOrderId(ORDER_ID)).thenReturn(List.of(appOrder));
        when(appMarketAppOrderRepository.markSettled(11L)).thenReturn(true);
        when(appMarketAppRepository.get(APP_ID)).thenReturn(appConfig(List.of(
                scope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL, List.of(), "100"))));

        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, SETTLE_TIME);

        assertTrue(plans.isEmpty());
        verify(appMarketAppOrderRepository).markSettled(11L);
    }

    @Test
    @DisplayName("作用域拆分: 活动类全部归指定商品作用域")
    void settleByNode_activityScopes_allGoods() {
        AppMarketAppOrderDTO appOrder = order(AppMarketEnum.SettlementTime.RECEIVED,
                item(9001L, "50"), item(9002L, "30"));
        appOrder.setAppType(AppMarketEnum.AppType.PARTNER_ORDER);
        when(appMarketAppOrderRepository.listPendingByOrderId(ORDER_ID)).thenReturn(List.of(appOrder));
        when(appMarketAppOrderRepository.markSettled(11L)).thenReturn(true);
        AppMarketAppDTO app = appConfig(List.of(scope(AppMarketEnum.RewardScopeType.GOODS,
                List.of(role(FissionEnum.Role.ORDER_USER, "10", "0")), "100")));
        app.setAppType(AppMarketEnum.AppType.PARTNER_ORDER);
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app);

        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, SETTLE_TIME);

        assertEquals(1, plans.size());
        assertEquals(AppMarketEnum.RewardScopeType.GOODS, plans.get(0).getScopeType());
        assertAmount("8", plans.get(0).getInstallmentAmount());
    }

    @Test
    @DisplayName("邀请链 1~4 代: 按代际解析受益人")
    void settleByNode_inviteChainResolved() {
        stubDefaultOrder(appConfig(List.of(scope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL,
                List.of(role(FissionEnum.Role.DIRECT_PARENT, "1", "0"),
                        role(FissionEnum.Role.INDIRECT_PARENT, "1", "0"),
                        role(FissionEnum.Role.GENERATION_THIRD, "1", "0"),
                        role(FissionEnum.Role.GENERATION_FOURTH, "1", "0")), "100"))));
        when(appMarketAccountApi.inviteChain(MEMBER_ID, 4)).thenReturn(List.of(101L, 102L, 103L, 104L));

        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, SETTLE_TIME);

        assertEquals(4, plans.size());
        Map<FissionEnum.Role, Long> byRole = plans.stream()
                .collect(Collectors.toMap(AppMarketRewardPlanDTO::getRole, AppMarketRewardPlanDTO::getBenefitAccountId));
        assertEquals(101L, byRole.get(FissionEnum.Role.DIRECT_PARENT));
        assertEquals(102L, byRole.get(FissionEnum.Role.INDIRECT_PARENT));
        assertEquals(103L, byRole.get(FissionEnum.Role.GENERATION_THIRD));
        assertEquals(104L, byRole.get(FissionEnum.Role.GENERATION_FOURTH));
    }

    @Test
    @DisplayName("邀请链不足: 缺失代际跳过, 其余角色正常")
    void settleByNode_inviteChainInsufficient_skips() {
        stubDefaultOrder(appConfig(List.of(scope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL,
                List.of(role(FissionEnum.Role.DIRECT_PARENT, "1", "0"),
                        role(FissionEnum.Role.INDIRECT_PARENT, "1", "0")), "100"))));
        when(appMarketAccountApi.inviteChain(MEMBER_ID, 4)).thenReturn(List.of(101L));

        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, SETTLE_TIME);

        assertEquals(1, plans.size());
        assertEquals(FissionEnum.Role.DIRECT_PARENT, plans.get(0).getRole());
    }

    @Test
    @DisplayName("店主缺失: 店主与店主的直接上级同时跳过")
    void settleByNode_storeMissing_skipsStoreRoles() {
        stubDefaultOrder(appConfig(List.of(scope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL,
                List.of(role(FissionEnum.Role.ORDER_USER, "1", "0"),
                        role(FissionEnum.Role.STORE_OWNER, "1", "0"),
                        role(FissionEnum.Role.STORE_OWNER_PARENT, "1", "0")), "100"))));
        when(appMarketStoreApi.storeOwnerId(STORE_ID)).thenReturn(null);

        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, SETTLE_TIME);

        assertEquals(1, plans.size());
        assertEquals(FissionEnum.Role.ORDER_USER, plans.get(0).getRole());
        verify(appMarketAccountApi, never()).inviteChain(OWNER_ID, 1);
    }

    @Test
    @DisplayName("店主的直接上级非店主: 该角色跳过")
    void settleByNode_ownerParentNotStoreOwner_skipped() {
        stubDefaultOrder(appConfig(List.of(scope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL,
                List.of(role(FissionEnum.Role.STORE_OWNER, "1", "0"),
                        role(FissionEnum.Role.STORE_OWNER_PARENT, "1", "0")), "100"))));
        when(appMarketStoreApi.storeOwnerId(STORE_ID)).thenReturn(OWNER_ID);
        when(appMarketAccountApi.inviteChain(OWNER_ID, 1)).thenReturn(List.of(OWNER_PARENT_ID));
        when(appMarketStoreApi.storeExists(OWNER_PARENT_ID)).thenReturn(false);

        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, SETTLE_TIME);

        assertEquals(1, plans.size());
        assertEquals(FissionEnum.Role.STORE_OWNER, plans.get(0).getRole());
        assertEquals(OWNER_ID, plans.get(0).getBenefitAccountId());
    }

    @Test
    @DisplayName("店主的直接上级为店主: 正常解析, 同一受益人按角色分别生成")
    void settleByNode_ownerParentResolved_sameBeneficiaryMultipleRoles() {
        stubDefaultOrder(appConfig(List.of(scope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL,
                List.of(role(FissionEnum.Role.DIRECT_PARENT, "1", "0"),
                        role(FissionEnum.Role.STORE_OWNER_PARENT, "1", "0")), "100"))));
        when(appMarketAccountApi.inviteChain(MEMBER_ID, 4)).thenReturn(List.of(OWNER_PARENT_ID));
        when(appMarketStoreApi.storeOwnerId(STORE_ID)).thenReturn(OWNER_ID);
        when(appMarketAccountApi.inviteChain(OWNER_ID, 1)).thenReturn(List.of(OWNER_PARENT_ID));
        when(appMarketStoreApi.storeExists(OWNER_PARENT_ID)).thenReturn(true);

        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, SETTLE_TIME);

        assertEquals(2, plans.size());
        assertTrue(plans.stream().allMatch(plan -> OWNER_PARENT_ID.equals(plan.getBenefitAccountId())));
        assertEquals(2, plans.stream().map(AppMarketRewardPlanDTO::getRole).distinct().count());
    }

    private void stubDefaultOrder(AppMarketAppDTO app) {
        AppMarketAppOrderDTO appOrder = order(AppMarketEnum.SettlementTime.RECEIVED, item(9001L, "100"));
        when(appMarketAppOrderRepository.listPendingByOrderId(ORDER_ID)).thenReturn(List.of(appOrder));
        when(appMarketAppOrderRepository.markSettled(11L)).thenReturn(true);
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app);
    }

    private AppMarketAppOrderDTO order(AppMarketEnum.SettlementTime settlementTime, AppMarketAppOrderItemDTO... items) {
        AppMarketAppOrderDTO appOrder = new AppMarketAppOrderDTO();
        appOrder.setId(11L);
        appOrder.setOrderId(ORDER_ID);
        appOrder.setOrderNo("O202612040000000001");
        appOrder.setAppId(APP_ID);
        appOrder.setAppType(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE);
        appOrder.setAccountId(MEMBER_ID);
        appOrder.setStoreId(STORE_ID);
        appOrder.setGoodsAmount(Money.sumBy(List.of(items), AppMarketAppOrderItemDTO::getGoodsAmount));
        appOrder.setItemSnapshot(List.of(items));
        appOrder.setSettlementTime(settlementTime);
        appOrder.setStatus(AppMarketEnum.AppOrderStatus.PENDING_SETTLE);
        return appOrder;
    }

    private AppMarketAppOrderItemDTO item(Long storeSpuId, String yuan) {
        AppMarketAppOrderItemDTO item = new AppMarketAppOrderItemDTO();
        item.setStoreSpuId(storeSpuId);
        item.setGoodsAmount(Money.of(yuan));
        return item;
    }

    private AppMarketAppDTO appConfig(List<AppMarketRewardScopeConfig> scopes) {
        AppMarketAppDTO app = new AppMarketAppDTO();
        app.setId(APP_ID);
        app.setAppType(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE);
        app.setStatus(CommonEnum.YesOrNo.YES);
        AppMarketAppDetailConfig config = new AppMarketAppDetailConfig();
        config.setSettlementTime(AppMarketEnum.SettlementTime.RECEIVED);
        config.setRewardScopes(scopes);
        app.setDetailConfig(config);
        return app;
    }

    private AppMarketRewardScopeConfig scope(AppMarketEnum.RewardScopeType scopeType,
                                             List<AppMarketRoleReward> roleRewards, String... cciRatios) {
        List<CciRewardInstallment> installments = new ArrayList<>();
        for (int index = 0; index < cciRatios.length; index++) {
            CciRewardInstallment installment = new CciRewardInstallment();
            installment.setSeq(index + 1);
            installment.setDelayDays(0);
            installment.setRatio(new BigDecimal(cciRatios[index]));
            installments.add(installment);
        }
        AppMarketRewardRuleTemplateConfig snapshot = new AppMarketRewardRuleTemplateConfig();
        snapshot.setJindouRatio(new BigDecimal("100"));
        snapshot.setCciRules(installments);
        AppMarketRewardRuleRef ref = new AppMarketRewardRuleRef();
        ref.setTemplateId(10L);
        ref.setSnapshot(snapshot);
        AppMarketRewardScopeConfig scope = new AppMarketRewardScopeConfig();
        scope.setScopeType(scopeType);
        scope.setRewardRule(ref);
        scope.setRoleRewards(roleRewards);
        return scope;
    }

    private AppMarketRoleReward role(FissionEnum.Role role, String jindouRatio, String cciRatio) {
        AppMarketRoleReward reward = new AppMarketRoleReward();
        reward.setRole(role);
        reward.setJindouRatio(new BigDecimal(jindouRatio));
        reward.setCciRatio(new BigDecimal(cciRatio));
        return reward;
    }

    private void assertAmount(String yuan, Money money) {
        assertEquals(0, money.getAmount().compareTo(new BigDecimal(yuan)));
    }
}
