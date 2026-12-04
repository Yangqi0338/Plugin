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
import java.util.Map;
import java.util.function.Function;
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
 * 应用订单匹配与事实记录测试
 *
 * <p>覆盖两条匹配路径: 活动类按来源直查 (商品全命中)、模板类按商品反查 (部分命中计入);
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
        when(appMarketAppRepository.get(APP_ID))
                .thenReturn(app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.YES, PAY_TIME.minusDays(1)));
        when(appMarketAppGoodsRepository.listByAppId(APP_ID))
                .thenReturn(List.of(goodsRow(APP_ID, 9001L), goodsRow(APP_ID, 9002L)));
        when(appMarketAppOrderRepository.save(any())).thenReturn(90001L);

        List<AppMarketAppOrderDTO> result = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}",
                        item(1L, 9001L, "50.00"), item(2L, 9002L, "30.00")));

        assertEquals(1, result.size());
        AppMarketAppOrderDTO order = result.get(0);
        assertEquals(90001L, order.getId());
        assertEquals(APP_ID, order.getAppId());
        assertEquals(AppMarketEnum.AppType.PARTNER_ORDER, order.getAppType());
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
        when(appMarketAppGoodsRepository.listByGoodsIds(anyList())).thenReturn(List.of());

        List<AppMarketAppOrderDTO> result = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}",
                        item(1L, 9001L, "50.00"), item(2L, 9999L, "30.00")));

        assertTrue(result.isEmpty());
        verify(appMarketAppOrderRepository, never()).save(any());
    }

    @Test
    @DisplayName("活动类停用: 不处理")
    void handlePaySuccess_activityDisabled_skips() {
        when(appMarketAppRepository.get(APP_ID))
                .thenReturn(app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.NO, PAY_TIME.minusDays(1)));
        when(appMarketAppGoodsRepository.listByGoodsIds(anyList())).thenReturn(List.of());

        List<AppMarketAppOrderDTO> result = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}", item(1L, 9001L, "50.00")));

        assertTrue(result.isEmpty());
        verify(appMarketAppOrderRepository, never()).save(any());
    }

    @Test
    @DisplayName("活动类生效时间晚于支付时间: 不处理")
    void handlePaySuccess_activityNotEffectiveAtPayTime_skips() {
        when(appMarketAppRepository.get(APP_ID))
                .thenReturn(app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.YES, PAY_TIME.plusMinutes(1)));
        when(appMarketAppGoodsRepository.listByGoodsIds(anyList())).thenReturn(List.of());

        List<AppMarketAppOrderDTO> result = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}", item(1L, 9001L, "50.00")));

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("活动类生效时间等于支付时间: 命中")
    void handlePaySuccess_activityEffectiveAtPayTime_matched() {
        when(appMarketAppRepository.get(APP_ID))
                .thenReturn(app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.YES, PAY_TIME));
        when(appMarketAppGoodsRepository.listByAppId(APP_ID))
                .thenReturn(List.of(goodsRow(APP_ID, 9001L)));

        List<AppMarketAppOrderDTO> result = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}", item(1L, 9001L, "50.00")));

        assertEquals(1, result.size());
    }

    @Test
    @DisplayName("来源参数非法: 活动类不匹配")
    void handlePaySuccess_invalidSourceParam_skipsActivity() {
        when(appMarketAppGoodsRepository.listByGoodsIds(anyList())).thenReturn(List.of());

        List<AppMarketAppOrderDTO> result = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "oops", item(1L, 9001L, "50.00")));

        assertTrue(result.isEmpty());
        verify(appMarketAppRepository, never()).get(any());
    }

    @Test
    @DisplayName("无业务类型: 活动类不匹配, 模板照常按商品命中")
    void handlePaySuccess_noBizType_templateMatched() {
        when(appMarketAppGoodsRepository.listByGoodsIds(List.of(9001L, 9002L, 9003L)))
                .thenReturn(List.of(goodsRow(TEMPLATE_APP_ID, 9001L), goodsRow(TEMPLATE_APP_ID, 9002L)));
        when(appMarketAppRepository.listByIds(List.of(TEMPLATE_APP_ID)))
                .thenReturn(List.of(app(TEMPLATE_APP_ID, AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE,
                        CommonEnum.YesOrNo.YES, PAY_TIME.minusDays(1))));

        List<AppMarketAppOrderDTO> result = appMarketAppOrderDomain.handlePaySuccess(
                event(null, null,
                        item(1L, 9001L, "50.00"), item(2L, 9002L, "30.00"), item(3L, 9003L, "20.00")));

        assertEquals(1, result.size());
        AppMarketAppOrderDTO order = result.get(0);
        assertEquals(TEMPLATE_APP_ID, order.getAppId());
        assertEquals(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, order.getAppType());
        assertAmount("80", order.getGoodsAmount());
        assertEquals(2, order.getItemSnapshot().size());
        assertNull(order.getSourceAppType());
        assertNull(order.getSourceAppId());
        verify(appMarketAppRepository, never()).get(any());
    }

    @Test
    @DisplayName("来源应用与模板应用同单命中: 各落一行")
    void handlePaySuccess_activityAndTemplate_bothRecorded() {
        when(appMarketAppRepository.get(APP_ID))
                .thenReturn(app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.YES, PAY_TIME.minusDays(1)));
        when(appMarketAppGoodsRepository.listByAppId(APP_ID))
                .thenReturn(List.of(goodsRow(APP_ID, 9001L), goodsRow(APP_ID, 9002L)));
        when(appMarketAppGoodsRepository.listByGoodsIds(List.of(9001L, 9002L)))
                .thenReturn(List.of(goodsRow(TEMPLATE_APP_ID, 9001L)));
        when(appMarketAppRepository.listByIds(List.of(TEMPLATE_APP_ID)))
                .thenReturn(List.of(app(TEMPLATE_APP_ID, AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE,
                        CommonEnum.YesOrNo.YES, PAY_TIME.minusDays(1))));

        List<AppMarketAppOrderDTO> result = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}",
                        item(1L, 9001L, "50.00"), item(2L, 9002L, "30.00")));

        assertEquals(2, result.size());
        Map<Long, AppMarketAppOrderDTO> byAppId = result.stream()
                .collect(Collectors.toMap(AppMarketAppOrderDTO::getAppId, Function.identity()));
        assertAmount("80", byAppId.get(APP_ID).getGoodsAmount());
        assertEquals(APP_ID, byAppId.get(APP_ID).getSourceAppId());
        assertAmount("50", byAppId.get(TEMPLATE_APP_ID).getGoodsAmount());
        assertEquals(1, byAppId.get(TEMPLATE_APP_ID).getItemSnapshot().size());
        verify(appMarketAppOrderRepository).save(byAppId.get(APP_ID));
        verify(appMarketAppOrderRepository).save(byAppId.get(TEMPLATE_APP_ID));
    }

    @Test
    @DisplayName("模板应用停用: 不处理")
    void handlePaySuccess_templateDisabled_skips() {
        when(appMarketAppGoodsRepository.listByGoodsIds(anyList()))
                .thenReturn(List.of(goodsRow(TEMPLATE_APP_ID, 9001L)));
        when(appMarketAppRepository.listByIds(List.of(TEMPLATE_APP_ID)))
                .thenReturn(List.of(app(TEMPLATE_APP_ID, AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE,
                        CommonEnum.YesOrNo.NO, PAY_TIME.minusDays(1))));

        List<AppMarketAppOrderDTO> result = appMarketAppOrderDomain.handlePaySuccess(
                event(null, null, item(1L, 9001L, "50.00")));

        assertTrue(result.isEmpty());
        verify(appMarketAppOrderRepository, never()).save(any());
    }

    @Test
    @DisplayName("重复事件: 已存在不重复落行, 匹配结果照常返回")
    void handlePaySuccess_existingOrder_skipsInsert() {
        when(appMarketAppRepository.get(APP_ID))
                .thenReturn(app(APP_ID, AppMarketEnum.AppType.PARTNER_ORDER, CommonEnum.YesOrNo.YES, PAY_TIME.minusDays(1)));
        when(appMarketAppGoodsRepository.listByAppId(APP_ID))
                .thenReturn(List.of(goodsRow(APP_ID, 9001L)));
        when(appMarketAppGoodsRepository.listByGoodsIds(anyList())).thenReturn(List.of());
        when(appMarketAppOrderRepository.exists(ORDER_ID, APP_ID)).thenReturn(true);

        List<AppMarketAppOrderDTO> result = appMarketAppOrderDomain.handlePaySuccess(
                event("appmarket:activity", "{\"appId\":" + APP_ID + "}", item(1L, 9001L, "50.00")));

        assertEquals(1, result.size());
        assertNull(result.get(0).getId());
        verify(appMarketAppOrderRepository, never()).save(any());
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
