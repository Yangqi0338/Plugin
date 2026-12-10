package com.newzkl.platform.plugin.appmarket.application.ext;

import com.newzkl.platform.base.biz.order.model.req.OrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.req.OrderItemCommand;
import com.newzkl.platform.base.biz.order.model.req.RefundCommand;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketStoreGoodsApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppGoodsRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppOrderRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppRepository;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDetailConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppGoodsDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 应用市场订单业务扩展点测试
 *
 * <p>只认领自持 bizType: 合法来源放行, 伪造/停用/未生效/商品不全拦截, 其他类型零影响;
 * 取消/售后按应用订单事实快照的退款限制项拦截, 无事实行放行</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("应用市场订单业务扩展点")
class AppMarketOrderBizExtTest {

    /** 来源应用ID */
    private static final Long APP_ID = 88L;
    /** 订单商品铺货行ID (SKU 行) */
    private static final Long STORE_GOODS_ID = 1L;
    /** 铺货表 SPU 行ID */
    private static final Long SPU_GOODS_ID = 9001L;
    /** 订单ID */
    private static final Long ORDER_ID = 77001L;
    /** 订单门店ID */
    private static final Long STORE_ID = 55L;
    /** 范围外门店ID */
    private static final Long OTHER_STORE_ID = 56L;

    @Mock
    private AppMarketAppRepository appMarketAppRepository;
    @Mock
    private AppMarketAppGoodsRepository appMarketAppGoodsRepository;
    @Mock
    private AppMarketAppOrderRepository appMarketAppOrderRepository;
    @Mock
    private AppMarketStoreGoodsApi appMarketStoreGoodsApi;

    @InjectMocks
    private AppMarketOrderBizExt appMarketOrderBizExt;

    @BeforeEach
    void setUp() {
        when(appMarketAppGoodsRepository.listByAppId(APP_ID)).thenReturn(List.of(goodsRow(SPU_GOODS_ID)));
        when(appMarketStoreGoodsApi.listOrderRowsByIds(List.of(STORE_GOODS_ID)))
                .thenReturn(List.of(storeGoodsRow(STORE_GOODS_ID, SPU_GOODS_ID, STORE_ID)));
    }

    @Test
    @DisplayName("非本插件业务类型零影响")
    void preCreateCheck_otherBizType_passesThrough() {
        OrderCreateCommand command = command("cci:activity", "{\"activityId\":1}");

        assertDoesNotThrow(() -> appMarketOrderBizExt.preCreateCheck(command));

        verifyNoInteractions(appMarketAppRepository, appMarketAppGoodsRepository, appMarketStoreGoodsApi);
    }

    @Test
    @DisplayName("合法来源通过")
    void preCreateCheck_validSource_passes() {
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(CommonEnum.YesOrNo.YES, hoursAgo(1)));

        assertDoesNotThrow(() -> appMarketOrderBizExt.preCreateCheck(validCommand()));
    }

    @Test
    @DisplayName("缺少来源参数按拦截处理")
    void preCreateCheck_missingParam_rejected() {
        assertThrows(BusinessException.class,
                () -> appMarketOrderBizExt.preCreateCheck(command("appmarket:activity", null)));
        assertThrows(BusinessException.class,
                () -> appMarketOrderBizExt.preCreateCheck(command("appmarket:activity", "{\"other\":1}")));
    }

    @Test
    @DisplayName("伪造来源应用拦截")
    void preCreateCheck_appMissing_rejected() {
        when(appMarketAppRepository.get(APP_ID)).thenReturn(null);

        assertThrows(BusinessException.class, () -> appMarketOrderBizExt.preCreateCheck(validCommand()));
    }

    @Test
    @DisplayName("停用应用拦截")
    void preCreateCheck_appDisabled_rejected() {
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(CommonEnum.YesOrNo.NO, hoursAgo(1)));

        assertThrows(BusinessException.class, () -> appMarketOrderBizExt.preCreateCheck(validCommand()));
    }

    @Test
    @DisplayName("未生效应用拦截")
    void preCreateCheck_appNotEffective_rejected() {
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(CommonEnum.YesOrNo.YES, hoursAgo(-1)));

        assertThrows(BusinessException.class, () -> appMarketOrderBizExt.preCreateCheck(validCommand()));
    }

    @Test
    @DisplayName("商品不属于应用集合拦截")
    void preCreateCheck_goodsNotInApp_rejected() {
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(CommonEnum.YesOrNo.YES, hoursAgo(1)));
        when(appMarketAppGoodsRepository.listByAppId(APP_ID)).thenReturn(List.of(goodsRow(1L), goodsRow(2L)));

        assertThrows(BusinessException.class, () -> appMarketOrderBizExt.preCreateCheck(validCommand()));
    }

    @Test
    @DisplayName("铺货行换码失败拦截")
    void preCreateCheck_goodsMappingEmpty_rejected() {
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(CommonEnum.YesOrNo.YES, hoursAgo(1)));
        when(appMarketStoreGoodsApi.listOrderRowsByIds(anyList())).thenReturn(List.of());

        assertThrows(BusinessException.class, () -> appMarketOrderBizExt.preCreateCheck(validCommand()));
    }

    @Test
    @DisplayName("指定门店范围内建单通过")
    void preCreateCheck_storeInScope_passes() {
        when(appMarketAppRepository.get(APP_ID)).thenReturn(
                storeScopedApp(AppMarketEnum.StoreScopeType.SPECIFIED, List.of(STORE_ID)));

        assertDoesNotThrow(() -> appMarketOrderBizExt.preCreateCheck(validCommand()));
    }

    @Test
    @DisplayName("指定门店范围外拦截建单")
    void preCreateCheck_storeOutOfScope_rejected() {
        when(appMarketAppRepository.get(APP_ID)).thenReturn(
                storeScopedApp(AppMarketEnum.StoreScopeType.SPECIFIED, List.of(OTHER_STORE_ID)));

        assertThrows(BusinessException.class, () -> appMarketOrderBizExt.preCreateCheck(validCommand()));
    }

    @Test
    @DisplayName("全部范围或缺省不校验门店")
    void preCreateCheck_storeScopeNotConfigured_passes() {
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(CommonEnum.YesOrNo.YES, hoursAgo(1)));

        assertDoesNotThrow(() -> appMarketOrderBizExt.preCreateCheck(validCommand()));
    }

    @Test
    @DisplayName("订单门店无法解析拦截")
    void preCreateCheck_storeUnresolved_rejected() {
        when(appMarketAppRepository.get(APP_ID)).thenReturn(
                storeScopedApp(AppMarketEnum.StoreScopeType.SPECIFIED, List.of(STORE_ID)));
        when(appMarketStoreGoodsApi.listOrderRowsByIds(List.of(STORE_GOODS_ID)))
                .thenReturn(List.of(storeGoodsRow(STORE_GOODS_ID, SPU_GOODS_ID, null)));

        assertThrows(BusinessException.class, () -> appMarketOrderBizExt.preCreateCheck(validCommand()));
    }

    @Test
    @DisplayName("商品归属与门店归属共用一次铺货行查询")
    void preCreateCheck_goodsRowsQueriedOnce() {
        when(appMarketAppRepository.get(APP_ID)).thenReturn(
                storeScopedApp(AppMarketEnum.StoreScopeType.SPECIFIED, List.of(STORE_ID)));

        assertDoesNotThrow(() -> appMarketOrderBizExt.preCreateCheck(validCommand()));

        verify(appMarketStoreGoodsApi, times(1)).listOrderRowsByIds(List.of(STORE_GOODS_ID));
    }

    @Test
    @DisplayName("取消与售后挂点空订单空命令直接放行, 不查应用事实")
    void cancelAndRefund_nullInput_passesThrough() {
        assertDoesNotThrow(() -> appMarketOrderBizExt.preCancelCheck(null));
        assertDoesNotThrow(() -> appMarketOrderBizExt.preRefundCheck(null, null));

        verifyNoInteractions(appMarketAppRepository, appMarketAppGoodsRepository,
                appMarketAppOrderRepository, appMarketStoreGoodsApi);
    }

    // ---------- preCancelCheck ----------

    @Test
    @DisplayName("取消·快照含 NO_CANCEL: 拒绝取消")
    void preCancelCheck_noCancelLimited_rejected() {
        givenFacts(List.of(AppMarketEnum.RefundRestriction.NO_CANCEL));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> appMarketOrderBizExt.preCancelCheck(orderRes()));
        assertEquals("该应用不支持取消", ex.getMessage());
    }

    @Test
    @DisplayName("取消·快照不含 NO_CANCEL: 放行")
    void preCancelCheck_notNoCancelLimited_passes() {
        givenFacts(List.of(AppMarketEnum.RefundRestriction.NO_REFUND_ONLY));

        assertDoesNotThrow(() -> appMarketOrderBizExt.preCancelCheck(orderRes()));
    }

    @Test
    @DisplayName("取消·无应用订单事实: 放行")
    void preCancelCheck_noFact_passes() {
        givenFacts(List.of());

        assertDoesNotThrow(() -> appMarketOrderBizExt.preCancelCheck(orderRes()));
    }

    // ---------- preRefundCheck ----------

    @Test
    @DisplayName("售后·快照含 NO_REFUND_ONLY: 仅退款被拦截")
    void preRefundCheck_refundOnlyLimited_rejected() {
        givenFacts(List.of(AppMarketEnum.RefundRestriction.NO_REFUND_ONLY));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> appMarketOrderBizExt.preRefundCheck(orderRes(), refundCommand(RefundEnum.RefundType.MONEY)));
        assertEquals("该应用不支持仅退款", ex.getMessage());
    }

    @Test
    @DisplayName("售后·快照含 NO_RETURN_REFUND: 退货退款被拦截")
    void preRefundCheck_returnRefundLimited_rejected() {
        givenFacts(List.of(AppMarketEnum.RefundRestriction.NO_RETURN_REFUND));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> appMarketOrderBizExt.preRefundCheck(orderRes(), refundCommand(RefundEnum.RefundType.MONEY_GOODS)));
        assertEquals("该应用不支持退货退款", ex.getMessage());
    }

    @Test
    @DisplayName("售后·限制项不交叉: 仅禁退货退款时仅退款放行, 仅禁仅退款时退货退款放行")
    void preRefundCheck_limitNotMatchRefundType_passes() {
        givenFacts(List.of(AppMarketEnum.RefundRestriction.NO_RETURN_REFUND));
        assertDoesNotThrow(() -> appMarketOrderBizExt.preRefundCheck(
                orderRes(), refundCommand(RefundEnum.RefundType.MONEY)));

        givenFacts(List.of(AppMarketEnum.RefundRestriction.NO_REFUND_ONLY));
        assertDoesNotThrow(() -> appMarketOrderBizExt.preRefundCheck(
                orderRes(), refundCommand(RefundEnum.RefundType.MONEY_GOODS)));
    }

    @Test
    @DisplayName("售后·快照含 NO_EXCHANGE: 两种现有售后类型均不拦截")
    void preRefundCheck_onlyExchangeLimited_passes() {
        givenFacts(List.of(AppMarketEnum.RefundRestriction.NO_EXCHANGE));

        assertDoesNotThrow(() -> appMarketOrderBizExt.preRefundCheck(
                orderRes(), refundCommand(RefundEnum.RefundType.MONEY)));
        assertDoesNotThrow(() -> appMarketOrderBizExt.preRefundCheck(
                orderRes(), refundCommand(RefundEnum.RefundType.MONEY_GOODS)));
    }

    @Test
    @DisplayName("售后·无应用订单事实: 放行")
    void preRefundCheck_noFact_passes() {
        givenFacts(List.of());

        assertDoesNotThrow(() -> appMarketOrderBizExt.preRefundCheck(
                orderRes(), refundCommand(RefundEnum.RefundType.MONEY)));
    }

    @Test
    @DisplayName("售后·多事实行任一含限制项: 拦截")
    void preRefundCheck_anyFactLimited_rejected() {
        when(appMarketAppOrderRepository.listByOrderId(ORDER_ID)).thenReturn(List.of(
                fact(List.of(AppMarketEnum.RefundRestriction.NO_CANCEL)),
                fact(List.of(AppMarketEnum.RefundRestriction.NO_REFUND_ONLY))));

        assertThrows(BusinessException.class, () -> appMarketOrderBizExt.preRefundCheck(
                orderRes(), refundCommand(RefundEnum.RefundType.MONEY)));
    }

    /**
     * mock 订单下的应用订单事实行 (空列表表示无事实行)
     *
     * @param refundRestrictions 退款限制快照
     */
    private void givenFacts(List<AppMarketEnum.RefundRestriction> refundRestrictions) {
        when(appMarketAppOrderRepository.listByOrderId(ORDER_ID))
                .thenReturn(refundRestrictions.isEmpty() ? List.of() : List.of(fact(refundRestrictions)));
    }

    /**
     * 构造应用订单事实行
     *
     * @param refundRestrictions 退款限制快照
     * @return 应用订单事实
     */
    private AppMarketAppOrderDTO fact(List<AppMarketEnum.RefundRestriction> refundRestrictions) {
        AppMarketAppOrderDTO fact = new AppMarketAppOrderDTO();
        fact.setOrderId(ORDER_ID);
        fact.setRefundRestrictions(refundRestrictions);
        return fact;
    }

    /**
     * 构造订单聚合
     *
     * @return 订单聚合
     */
    private OrderRes orderRes() {
        OrderRes orderRes = new OrderRes();
        orderRes.setId(ORDER_ID);
        return orderRes;
    }

    /**
     * 构造售后发起命令
     *
     * @param refundType 售后类型
     * @return 售后命令
     */
    private RefundCommand refundCommand(RefundEnum.RefundType refundType) {
        RefundCommand command = new RefundCommand();
        command.setRefundType(refundType);
        command.setOrderNo("O202612030000000001");
        return command;
    }

    private OrderCreateCommand validCommand() {
        return command("appmarket:activity", "{\"appId\":" + APP_ID + "}");
    }

    private OrderCreateCommand command(String bizType, String bizParam) {
        OrderCreateCommand command = new OrderCreateCommand();
        command.setBizType(bizType);
        command.setBizParam(bizParam);
        OrderItemCommand item = new OrderItemCommand();
        item.setStoreGoodsId(STORE_GOODS_ID);
        item.setSkuId(2L);
        item.setCount(1);
        command.setOrderGoodsList(List.of(item));
        return command;
    }

    private AppMarketAppDTO app(CommonEnum.YesOrNo status, LocalDateTime effectiveTime) {
        AppMarketAppDTO app = new AppMarketAppDTO();
        app.setId(APP_ID);
        app.setAppType(AppMarketEnum.AppType.PARTNER_ORDER);
        app.setStatus(status);
        app.setEffectiveTime(effectiveTime);
        return app;
    }

    private AppMarketAppDTO storeScopedApp(AppMarketEnum.StoreScopeType scopeType, List<Long> storeIds) {
        AppMarketAppDTO app = app(CommonEnum.YesOrNo.YES, hoursAgo(1));
        AppMarketAppDetailConfig config = new AppMarketAppDetailConfig();
        config.setStoreScopeType(scopeType);
        config.setStoreIds(storeIds);
        app.setDetailConfig(config);
        return app;
    }

    private AppMarketAppGoodsDTO goodsRow(Long goodsId) {
        AppMarketAppGoodsDTO row = new AppMarketAppGoodsDTO();
        row.setAppId(APP_ID);
        row.setGoodsId(goodsId);
        return row;
    }

    private StoreGoodsDetailRpcVO storeGoodsRow(Long id, Long goodsId, Long storeId) {
        StoreGoodsDetailRpcVO row = new StoreGoodsDetailRpcVO();
        row.setId(id);
        row.setGoodsId(goodsId);
        row.setStoreId(storeId);
        return row;
    }

    private static LocalDateTime hoursAgo(long hours) {
        return LocalDateTime.now().minusHours(hours);
    }
}
