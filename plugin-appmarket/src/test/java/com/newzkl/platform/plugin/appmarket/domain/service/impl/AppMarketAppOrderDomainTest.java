package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.newzkl.platform.base.biz.order.model.event.OrderGoodsSoldEvent;
import com.newzkl.platform.base.biz.order.model.event.OrderGoodsSoldItem;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppGoodsRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppOrderRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppRepository;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDetailConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppGoodsDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderItemDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardScopeConfig;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 应用订单匹配与事实记录测试
 *
 * <p>覆盖两条匹配路径: 活动类按来源直查 (商品全命中)、模板类按门店所有商品全量命中;
 * 启用/生效/货款口径/幂等逐项断言</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("应用订单匹配与事实记录")
class AppMarketAppOrderDomainTest {

    /** 支付时间 */
    private static final LocalDateTime PAY_TIME = LocalDateTime.of(2026, 12, 3, 10, 0);
    /** 活动应用ID */
    private static final Long APP_ID = 88L;
    /** 模板应用ID */
    private static final Long TEMPLATE_APP_ID = 300L;
    /** 订单ID */
    private static final Long ORDER_ID = 7001L;
    /** 下单会员 */
    private static final Long MEMBER_ID = 1001L;
    /** 渠道商 */
    private static final Long CHANNEL_ID = 10L;
    /** 门店 */
    private static final Long STORE_ID = 1L;

    @Mock
    private AppMarketAppRepository appMarketAppRepository;
    @Mock
    private AppMarketAppGoodsRepository appMarketAppGoodsRepository;
    @Mock
    private AppMarketAppOrderRepository appMarketAppOrderRepository;

    @InjectMocks
    private AppMarketAppOrderDomainImpl appMarketAppOrderDomain;

    @BeforeEach
    void setUp() {
        when(appMarketAppOrderRepository.exists(anyLong(), anyLong())).thenReturn(false);
    }

    @Test
    @DisplayName("活动类来源命中: 全行落事实, 金额取货款合计")
    void handlePaySuccess_activityMatched_recordsAllLines() {
        AppMarketAppDTO matchedApp = app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER,
                CommonEnum.YesOrNo.YES, PAY_TIME.minusDays(1));
        AppMarketRewardScopeConfig goodsScope = new AppMarketRewardScopeConfig();
        goodsScope.setScopeType(AppMarketEnum.RewardScopeType.GOODS);
        goodsScope.setStoreGoodsIds(List.of(9001L, 9002L));
        matchedApp.getDetailConfig().setRewardScopes(List.of(goodsScope));
        when(appMarketAppRepository.get(APP_ID)).thenReturn(matchedApp);
        when(appMarketAppGoodsRepository.listByAppId(APP_ID))
                .thenReturn(List.of(goodsRow(APP_ID, 9001L), goodsRow(APP_ID, 9002L)));
        when(appMarketAppOrderRepository.save(any())).thenReturn(90001L);

        AppMarketAppOrderDTO order = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}",
                        item(1L, 9001L, "50.00"), item(2L, 9002L, "30.00")));

        assertNotNull(order);
        assertEquals(90001L, order.getId());
        assertEquals(APP_ID, order.getAppId());
        assertEquals(AppMarketEnum.AppType.PARTNER_ORDER, order.getAppType());
        assertNotNull(order.getScopeSnapshot());
        assertEquals(AppMarketEnum.RewardScopeType.GOODS, order.getScopeSnapshot().getScopeType());
        assertNull(order.getScopeSnapshot().getStoreGoodsIds());
        assertEquals(ORDER_ID, order.getOrderId());
        assertEquals("O202612030000000001", order.getOrderNo());
        assertEquals(MEMBER_ID, order.getAccountId());
        assertEquals(CHANNEL_ID, order.getChannelId());
        assertEquals(STORE_ID, order.getStoreId());
        assertAmount("80", order.getGoodsAmount());
        assertEquals(2, order.getItemSnapshot().size());
        assertAmount("50", order.getItemSnapshot().get(0).getGoodsAmount());
        assertEquals(9001L, order.getItemSnapshot().get(0).getStoreSpuId());
        assertEquals(AppMarketEnum.AppType.PARTNER_ORDER, order.getSourceAppType());
        assertEquals(APP_ID, order.getSourceAppId());
        assertEquals(AppMarketEnum.SettlementTime.RECEIVED, order.getSettlementTime());
        assertEquals(AppMarketEnum.AppOrderStatus.PENDING_SETTLE, order.getStatus());
        assertEquals(PAY_TIME, order.getPayTime());
        verify(appMarketAppOrderRepository).save(order);
    }

    @Test
    @DisplayName("活动类商品未全命中: 不生成应用订单")
    void handlePaySuccess_activityPartialHit_skipsActivity() {
        when(appMarketAppRepository.get(APP_ID))
                .thenReturn(app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.YES, PAY_TIME.minusDays(1)));
        when(appMarketAppGoodsRepository.listByAppId(APP_ID))
                .thenReturn(List.of(goodsRow(APP_ID, 9001L)));

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}",
                        item(1L, 9001L, "50.00"), item(2L, 9999L, "30.00")));

        assertNull(result);
        verify(appMarketAppOrderRepository, never()).save(any());
        verify(appMarketAppRepository, never()).listEffectiveTemplates(any());
    }

    @Test
    @DisplayName("活动类停用: 不处理")
    void handlePaySuccess_activityDisabled_skips() {
        when(appMarketAppRepository.get(APP_ID))
                .thenReturn(app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.NO, PAY_TIME.minusDays(1)));

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}", item(1L, 9001L, "50.00")));

        assertNull(result);
        verify(appMarketAppOrderRepository, never()).save(any());
        verify(appMarketAppRepository, never()).listEffectiveTemplates(any());
    }

    @Test
    @DisplayName("活动类生效时间晚于支付时间: 不处理")
    void handlePaySuccess_activityNotEffectiveAtPayTime_skips() {
        when(appMarketAppRepository.get(APP_ID))
                .thenReturn(app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.YES, PAY_TIME.plusMinutes(1)));

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}", item(1L, 9001L, "50.00")));

        assertNull(result);
    }

    @Test
    @DisplayName("活动类生效时间等于支付时间: 命中")
    void handlePaySuccess_activityEffectiveAtPayTime_matched() {
        when(appMarketAppRepository.get(APP_ID))
                .thenReturn(app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.YES, PAY_TIME));
        when(appMarketAppGoodsRepository.listByAppId(APP_ID))
                .thenReturn(List.of(goodsRow(APP_ID, 9001L)));

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}", item(1L, 9001L, "50.00")));

        assertNotNull(result);
    }

    @Test
    @DisplayName("来源参数非法: 活动订单不匹配, 也不回落模板")
    void handlePaySuccess_invalidSourceParam_skipsActivity() {

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "oops", item(1L, 9001L, "50.00")));

        assertNull(result);
        verify(appMarketAppRepository, never()).get(any());
        verify(appMarketAppRepository, never()).listEffectiveTemplates(any());
    }

    @Test
    @DisplayName("无业务类型: 模板配置门店所有商品即全部行命中")
    void handlePaySuccess_noBizType_templateAllLinesHit() {
        when(appMarketAppRepository.listEffectiveTemplates(PAY_TIME))
                .thenReturn(List.of(templateApp(PAY_TIME.minusDays(1),
                        AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL)));

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event(null, null,
                        item(1L, 9001L, "50.00"), item(2L, 9002L, "30.00"), item(3L, 9003L, "20.00")));

        assertNotNull(result);
        assertEquals(TEMPLATE_APP_ID, result.getAppId());
        assertEquals(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, result.getAppType());
        assertNotNull(result.getScopeSnapshot());
        assertEquals(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL, result.getScopeSnapshot().getScopeType());
        assertAmount("100", result.getGoodsAmount());
        assertEquals(3, result.getItemSnapshot().size());
        assertEquals(9003L, result.getItemSnapshot().get(2).getStoreSpuId());
        assertNull(result.getSourceAppType());
        assertNull(result.getSourceAppId());
        verify(appMarketAppRepository, never()).get(any());
        verify(appMarketAppGoodsRepository, never()).listByAppId(any());
    }

    @Test
    @DisplayName("活动来源订单: 只落活动应用订单, 不再匹配模板应用")
    void handlePaySuccess_activityOrder_notTemplateMatched() {
        when(appMarketAppRepository.get(APP_ID))
                .thenReturn(app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.YES, PAY_TIME.minusDays(1)));
        when(appMarketAppGoodsRepository.listByAppId(APP_ID))
                .thenReturn(List.of(goodsRow(APP_ID, 9001L), goodsRow(APP_ID, 9002L)));

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}",
                        item(1L, 9001L, "50.00"), item(2L, 9002L, "30.00")));

        assertNotNull(result);
        assertEquals(APP_ID, result.getAppId());
        assertAmount("80", result.getGoodsAmount());
        verify(appMarketAppRepository, never()).listEffectiveTemplates(any());
        verify(appMarketAppOrderRepository).save(result);
    }

    @Test
    @DisplayName("模板应用停用: 不处理")
    void handlePaySuccess_templateDisabled_skips() {
        AppMarketAppDTO disabled = templateApp(PAY_TIME.minusDays(1),
                AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL);
        disabled.setStatus(CommonEnum.YesOrNo.NO);
        when(appMarketAppRepository.listEffectiveTemplates(PAY_TIME)).thenReturn(List.of(disabled));

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event(null, null, item(1L, 9001L, "50.00")));

        assertNull(result);
        verify(appMarketAppOrderRepository, never()).save(any());
    }

    @Test
    @DisplayName("重复事件: 已存在不重复落行, 匹配结果照常返回")
    void handlePaySuccess_existingOrder_skipsInsert() {
        when(appMarketAppRepository.get(APP_ID))
                .thenReturn(app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.YES, PAY_TIME.minusDays(1)));
        when(appMarketAppGoodsRepository.listByAppId(APP_ID))
                .thenReturn(List.of(goodsRow(APP_ID, 9001L)));
        when(appMarketAppOrderRepository.exists(ORDER_ID, APP_ID)).thenReturn(true);

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}", item(1L, 9001L, "50.00")));

        assertNotNull(result);
        assertNull(result.getId());
        verify(appMarketAppOrderRepository, never()).save(any());
    }

    @Test
    @DisplayName("活动类命中: 命中明细 SPU 去重写入")
    void handlePaySuccess_activityMatched_recordsDistinctSpuIds() {
        when(appMarketAppRepository.get(APP_ID))
                .thenReturn(app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.YES, PAY_TIME.minusDays(1)));
        when(appMarketAppGoodsRepository.listByAppId(APP_ID))
                .thenReturn(List.of(goodsRow(APP_ID, 9001L), goodsRow(APP_ID, 9002L)));

        AppMarketAppOrderDTO order = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}",
                        item(1L, 9001L, "50.00"), item(2L, 9002L, "30.00")));

        assertEquals(List.of(9101L, 9102L), order.getSpuIds());
    }

    @Test
    @DisplayName("命中多行同一 SPU: 商品集合去重")
    void handlePaySuccess_duplicateSpu_linesDeduped() {
        when(appMarketAppRepository.get(APP_ID))
                .thenReturn(app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.YES, PAY_TIME.minusDays(1)));
        when(appMarketAppGoodsRepository.listByAppId(APP_ID))
                .thenReturn(List.of(goodsRow(APP_ID, 9001L), goodsRow(APP_ID, 9002L)));
        OrderGoodsSoldItem first = item(1L, 9001L, "50.00");
        OrderGoodsSoldItem second = item(2L, 9002L, "30.00");
        second.setSpuId(first.getSpuId());

        AppMarketAppOrderDTO order = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}", first, second));

        assertEquals(List.of(9101L), order.getSpuIds());
    }

    @Test
    @DisplayName("命中明细无 SPU: 商品集合为空列表")
    void handlePaySuccess_nullSpu_emptySpuIds() {
        when(appMarketAppRepository.get(APP_ID))
                .thenReturn(app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.YES, PAY_TIME.minusDays(1)));
        when(appMarketAppGoodsRepository.listByAppId(APP_ID))
                .thenReturn(List.of(goodsRow(APP_ID, 9001L)));
        OrderGoodsSoldItem line = item(1L, 9001L, "50.00");
        line.setSpuId(null);

        AppMarketAppOrderDTO order = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}", line));

        assertNotNull(order.getSpuIds());
        assertEquals(0, order.getSpuIds().size());
    }

    @Test
    @DisplayName("命中明细快照完整")
    void handlePaySuccess_itemSnapshotComplete() {
        when(appMarketAppRepository.get(APP_ID))
                .thenReturn(app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.YES, PAY_TIME.minusDays(1)));
        when(appMarketAppGoodsRepository.listByAppId(APP_ID))
                .thenReturn(List.of(goodsRow(APP_ID, 9001L)));

        appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}", item(1L, 9001L, "50.00")));

        ArgumentCaptor<AppMarketAppOrderDTO> captor = ArgumentCaptor.forClass(AppMarketAppOrderDTO.class);
        verify(appMarketAppOrderRepository).save(captor.capture());
        AppMarketAppOrderItemDTO item = captor.getValue().getItemSnapshot().get(0);
        assertEquals(1L, item.getSkuOrderId());
        assertEquals(9001L, item.getStoreSpuId());
        assertEquals(9101L, item.getSpuId());
        assertEquals(9201L, item.getSkuId());
        assertEquals(1, item.getCount());
        assertAmount("50", item.getGoodsAmount());
    }

    @Test
    @DisplayName("门店所有商品模板: 无指定商品关系也命中")
    void handlePaySuccess_storeGoodsTemplate_hit() {
        when(appMarketAppRepository.listEffectiveTemplates(PAY_TIME))
                .thenReturn(List.of(templateApp(PAY_TIME.minusDays(1),
                        AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL)));

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event(null, null, item(1L, 9001L, "50.00")));

        assertNotNull(result);
        assertEquals(TEMPLATE_APP_ID, result.getAppId());
        assertAmount("50", result.getGoodsAmount());
    }

    @Test
    @DisplayName("多行命中合并一条应用订单")
    void handlePaySuccess_multiLines_mergedSingleOrder() {
        when(appMarketAppRepository.listEffectiveTemplates(PAY_TIME))
                .thenReturn(List.of(templateApp(PAY_TIME.minusDays(1),
                        AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL)));

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event(null, null, item(1L, 9001L, "50.00"), item(2L, 9002L, "30.00")));

        assertNotNull(result);
        assertAmount("80", result.getGoodsAmount());
        assertEquals(2, result.getItemSnapshot().size());
    }

    @Test
    @DisplayName("模板配置指定商品作用域: 任一行命中即归指定商品, 全行落事实")
    void handlePaySuccess_templateGoodsScope_anyLineHit_goodsPriority() {
        AppMarketAppDTO template = templateApp(PAY_TIME.minusDays(1),
                AppMarketEnum.RewardScopeType.GOODS);
        template.getDetailConfig().getRewardScopes().get(0).setStoreGoodsIds(List.of(9001L));
        when(appMarketAppRepository.listEffectiveTemplates(PAY_TIME)).thenReturn(List.of(template));
        when(appMarketAppGoodsRepository.listByAppId(TEMPLATE_APP_ID))
                .thenReturn(List.of(goodsRow(TEMPLATE_APP_ID, 9001L)));

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event(null, null, item(1L, 9001L, "50.00"), item(2L, 9999L, "30.00")));

        assertNotNull(result);
        assertNotNull(result.getScopeSnapshot());
        assertEquals(AppMarketEnum.RewardScopeType.GOODS, result.getScopeSnapshot().getScopeType());
        assertNull(result.getScopeSnapshot().getStoreGoodsIds());
        assertAmount("80", result.getGoodsAmount());
        assertEquals(2, result.getItemSnapshot().size());
    }

    @Test
    @DisplayName("模板双作用域: 任一行命中指定商品即归指定商品")
    void handlePaySuccess_templateBothScopes_anyLineHit_goodsPriority() {
        when(appMarketAppRepository.listEffectiveTemplates(PAY_TIME))
                .thenReturn(List.of(templateApp(PAY_TIME.minusDays(1),
                        AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL,
                        AppMarketEnum.RewardScopeType.GOODS)));
        when(appMarketAppGoodsRepository.listByAppId(TEMPLATE_APP_ID))
                .thenReturn(List.of(goodsRow(TEMPLATE_APP_ID, 9002L)));

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event(null, null, item(1L, 9001L, "50.00"), item(2L, 9002L, "30.00")));

        assertNotNull(result);
        assertNotNull(result.getScopeSnapshot());
        assertEquals(AppMarketEnum.RewardScopeType.GOODS, result.getScopeSnapshot().getScopeType());
        assertAmount("80", result.getGoodsAmount());
    }

    @Test
    @DisplayName("模板双作用域: 无行命中指定商品则归门店所有商品")
    void handlePaySuccess_templateBothScopes_noLineHit_normalScope() {
        when(appMarketAppRepository.listEffectiveTemplates(PAY_TIME))
                .thenReturn(List.of(templateApp(PAY_TIME.minusDays(1),
                        AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL,
                        AppMarketEnum.RewardScopeType.GOODS)));
        when(appMarketAppGoodsRepository.listByAppId(TEMPLATE_APP_ID))
                .thenReturn(List.of(goodsRow(TEMPLATE_APP_ID, 9001L)));

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event(null, null, item(1L, 9002L, "50.00"), item(2L, 9003L, "30.00")));

        assertNotNull(result);
        assertNotNull(result.getScopeSnapshot());
        assertEquals(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL, result.getScopeSnapshot().getScopeType());
        assertAmount("80", result.getGoodsAmount());
    }

    @Test
    @DisplayName("模板仅指定商品作用域且无行命中: 不命中")
    void handlePaySuccess_templateGoodsOnly_noLineHit_notHit() {
        when(appMarketAppRepository.listEffectiveTemplates(PAY_TIME))
                .thenReturn(List.of(templateApp(PAY_TIME.minusDays(1),
                        AppMarketEnum.RewardScopeType.GOODS)));
        when(appMarketAppGoodsRepository.listByAppId(TEMPLATE_APP_ID))
                .thenReturn(List.of(goodsRow(TEMPLATE_APP_ID, 9001L)));

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event(null, null, item(1L, 9002L, "50.00")));

        assertNull(result);
        verify(appMarketAppOrderRepository, never()).save(any());
    }

    @Test
    @DisplayName("模板未生效: 不命中")
    void handlePaySuccess_templateNotEffective_notHit() {
        when(appMarketAppRepository.listEffectiveTemplates(PAY_TIME)).thenReturn(List.of());

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event(null, null, item(1L, 9001L, "50.00")));

        assertNull(result);
    }

    @Test
    @DisplayName("多模板返回: 当期只取第一条模板参与匹配")
    void handlePaySuccess_multipleTemplates_usesFirst() {
        AppMarketAppDTO first = templateApp(PAY_TIME.minusDays(1),
                AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL);
        first.setId(301L);
        AppMarketAppDTO second = templateApp(PAY_TIME.minusDays(1),
                AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL);
        second.setId(302L);
        when(appMarketAppRepository.listEffectiveTemplates(PAY_TIME)).thenReturn(List.of(first, second));

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event(null, null, item(1L, 9001L, "50.00")));

        assertNotNull(result);
        assertEquals(301L, result.getAppId());
    }

    @Test
    @DisplayName("活动类命中: 快照应用退款限制")
    void handlePaySuccess_activityMatched_snapshotsRefundRestrictions() {
        AppMarketAppDTO app = app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.YES, PAY_TIME.minusDays(1));
        app.getDetailConfig().setRefundRestrictions(List.of(AppMarketEnum.RefundRestriction.NO_REFUND_ONLY));
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app);
        when(appMarketAppGoodsRepository.listByAppId(APP_ID))
                .thenReturn(List.of(goodsRow(APP_ID, 9001L)));

        AppMarketAppOrderDTO order = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}", item(1L, 9001L, "50.00")));

        assertEquals(List.of(AppMarketEnum.RefundRestriction.NO_REFUND_ONLY), order.getRefundRestrictions());
    }

    @Test
    @DisplayName("模板类命中: 快照应用退款限制")
    void handlePaySuccess_templateMatched_snapshotsRefundRestrictions() {
        AppMarketAppDTO template = templateApp(PAY_TIME.minusDays(1),
                AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL);
        template.getDetailConfig().setRefundRestrictions(List.of(AppMarketEnum.RefundRestriction.NO_RETURN_REFUND));
        when(appMarketAppRepository.listEffectiveTemplates(PAY_TIME)).thenReturn(List.of(template));

        AppMarketAppOrderDTO order = appMarketAppOrderDomain.handlePaySuccess(
                event(null, null, item(1L, 9001L, "50.00")));

        assertEquals(List.of(AppMarketEnum.RefundRestriction.NO_RETURN_REFUND), order.getRefundRestrictions());
    }

    @Test
    @DisplayName("未配置退款限制: 快照空列表")
    void handlePaySuccess_emptyRefundRestrictions_snapshotsEmpty() {
        AppMarketAppDTO app = app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.YES, PAY_TIME.minusDays(1));
        app.getDetailConfig().setRefundRestrictions(List.of());
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app);
        when(appMarketAppGoodsRepository.listByAppId(APP_ID))
                .thenReturn(List.of(goodsRow(APP_ID, 9001L)));

        AppMarketAppOrderDTO order = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}", item(1L, 9001L, "50.00")));

        assertEquals(List.of(), order.getRefundRestrictions());
    }

    @Test
    @DisplayName("活动订单门店在指定范围内: 命中")
    void handlePaySuccess_activityStoreInScope_matched() {
        AppMarketAppDTO app = app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.YES,
                PAY_TIME.minusDays(1));
        app.getDetailConfig().setStoreScopeType(AppMarketEnum.StoreScopeType.SPECIFIED);
        app.getDetailConfig().setStoreIds(List.of(STORE_ID));
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app);
        when(appMarketAppGoodsRepository.listByAppId(APP_ID))
                .thenReturn(List.of(goodsRow(APP_ID, 9001L)));

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}", item(1L, 9001L, "50.00")));

        assertNotNull(result);
        assertEquals(APP_ID, result.getAppId());
    }

    @Test
    @DisplayName("活动订单门店在范围外: 不命中且不回落模板")
    void handlePaySuccess_activityStoreOutOfScope_notHit() {
        AppMarketAppDTO app = app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.YES,
                PAY_TIME.minusDays(1));
        app.getDetailConfig().setStoreScopeType(AppMarketEnum.StoreScopeType.SPECIFIED);
        app.getDetailConfig().setStoreIds(List.of(STORE_ID + 100));
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app);
        when(appMarketAppGoodsRepository.listByAppId(APP_ID))
                .thenReturn(List.of(goodsRow(APP_ID, 9001L)));

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}", item(1L, 9001L, "50.00")));

        assertNull(result);
        verify(appMarketAppOrderRepository, never()).save(any());
        verify(appMarketAppRepository, never()).listEffectiveTemplates(any());
    }

    @Test
    @DisplayName("模板订单门店在指定范围内: 命中")
    void handlePaySuccess_templateStoreInScope_matched() {
        AppMarketAppDTO template = templateApp(PAY_TIME.minusDays(1),
                AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL);
        template.getDetailConfig().setStoreScopeType(AppMarketEnum.StoreScopeType.SPECIFIED);
        template.getDetailConfig().setStoreIds(List.of(STORE_ID));
        when(appMarketAppRepository.listEffectiveTemplates(PAY_TIME)).thenReturn(List.of(template));

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event(null, null, item(1L, 9001L, "50.00")));

        assertNotNull(result);
        assertEquals(TEMPLATE_APP_ID, result.getAppId());
    }

    @Test
    @DisplayName("模板订单门店在范围外: 不命中")
    void handlePaySuccess_templateStoreOutOfScope_notHit() {
        AppMarketAppDTO template = templateApp(PAY_TIME.minusDays(1),
                AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL);
        template.getDetailConfig().setStoreScopeType(AppMarketEnum.StoreScopeType.SPECIFIED);
        template.getDetailConfig().setStoreIds(List.of(STORE_ID + 100));
        when(appMarketAppRepository.listEffectiveTemplates(PAY_TIME)).thenReturn(List.of(template));

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event(null, null, item(1L, 9001L, "50.00")));

        assertNull(result);
        verify(appMarketAppOrderRepository, never()).save(any());
    }

    @Test
    @DisplayName("指定门店且订单门店为空: 不命中")
    void handlePaySuccess_storeScopeSpecified_nullStoreId_notHit() {
        AppMarketAppDTO app = app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.YES,
                PAY_TIME.minusDays(1));
        app.getDetailConfig().setStoreScopeType(AppMarketEnum.StoreScopeType.SPECIFIED);
        app.getDetailConfig().setStoreIds(List.of(STORE_ID));
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app);
        when(appMarketAppGoodsRepository.listByAppId(APP_ID))
                .thenReturn(List.of(goodsRow(APP_ID, 9001L)));
        OrderGoodsSoldEvent event = event("appmarket:activity",
                "{\"appId\":" + APP_ID + "}", item(1L, 9001L, "50.00"));
        event.setStoreId(null);

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(event);

        assertNull(result);
    }

    @Test
    @DisplayName("全部范围: 匹配结果与未引入门店范围一致")
    void handlePaySuccess_storeScopeAll_matchedAsBefore() {
        AppMarketAppDTO app = app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.YES,
                PAY_TIME.minusDays(1));
        app.getDetailConfig().setStoreScopeType(AppMarketEnum.StoreScopeType.ALL);
        app.getDetailConfig().setStoreIds(List.of());
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app);
        when(appMarketAppGoodsRepository.listByAppId(APP_ID))
                .thenReturn(List.of(goodsRow(APP_ID, 9001L)));

        AppMarketAppOrderDTO result = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}", item(1L, 9001L, "50.00")));

        assertNotNull(result);
    }

    private AppMarketAppDTO templateApp(LocalDateTime effectiveTime, AppMarketEnum.RewardScopeType... scopeTypes) {
        AppMarketAppDTO app = app(TEMPLATE_APP_ID, AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE,
                CommonEnum.YesOrNo.YES, effectiveTime);
        AppMarketAppDetailConfig config = new AppMarketAppDetailConfig();
        config.setSettlementTime(AppMarketEnum.SettlementTime.SETTLED);
        config.setRewardScopes(java.util.Arrays.stream(scopeTypes).map(scopeType -> {
            com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardScopeConfig scope =
                    new com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardScopeConfig();
            scope.setScopeType(scopeType);
            return scope;
        }).toList());
        app.setDetailConfig(config);
        return app;
    }

    private void assertAmount(String yuan, Money money) {
        assertEquals(0, money.getAmount().compareTo(new BigDecimal(yuan)));
    }

    private AppMarketAppDTO app(Long id, AppMarketEnum.AppType appType, CommonEnum.YesOrNo status,
                                LocalDateTime effectiveTime) {
        AppMarketAppDTO app = new AppMarketAppDTO();
        app.setId(id);
        app.setAppType(appType);
        app.setStatus(status);
        app.setEffectiveTime(effectiveTime);
        AppMarketAppDetailConfig config = new AppMarketAppDetailConfig();
        config.setSettlementTime(AppMarketEnum.SettlementTime.RECEIVED);
        app.setDetailConfig(config);
        return app;
    }

    private AppMarketAppGoodsDTO goodsRow(Long appId, Long goodsId) {
        AppMarketAppGoodsDTO row = new AppMarketAppGoodsDTO();
        row.setAppId(appId);
        row.setGoodsId(goodsId);
        return row;
    }

    private OrderGoodsSoldItem item(long skuOrderId, long storeSpuId, String goodsAmount) {
        OrderGoodsSoldItem item = new OrderGoodsSoldItem();
        item.setSkuOrderId(skuOrderId);
        item.setStoreSpuId(storeSpuId);
        item.setSpuId(storeSpuId + 100);
        item.setSkuId(storeSpuId + 200);
        item.setCount(1);
        item.setGoodsAmount(Money.of(goodsAmount));
        item.setFreightAmount(Money.of("5.00"));
        item.setDiscountAmount(Money.of("3.00"));
        item.setTotalServiceChange(Money.of("2.00"));
        item.setTotalAmount(Money.of("60.00"));
        return item;
    }

    private OrderGoodsSoldEvent event(String bizType, String bizParam, OrderGoodsSoldItem... items) {
        OrderGoodsSoldEvent event = new OrderGoodsSoldEvent();
        event.setOrderId(ORDER_ID);
        event.setOrderNo("O202612030000000001");
        event.setMemberId(MEMBER_ID);
        event.setChannelId(CHANNEL_ID);
        event.setStoreId(STORE_ID);
        event.setPayTime(PAY_TIME);
        event.setBizType(bizType);
        event.setBizParam(bizParam);
        event.setOrderItemList(List.of(items));
        return event;
    }
}
