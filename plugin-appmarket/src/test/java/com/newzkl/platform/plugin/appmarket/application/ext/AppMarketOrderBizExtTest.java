package com.newzkl.platform.plugin.appmarket.application.ext;

import com.newzkl.platform.base.biz.order.model.req.OrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.req.OrderItemCommand;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketStoreGoodsApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppGoodsRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppRepository;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppGoodsDTO;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 应用市场订单业务扩展点测试
 *
 * <p>只认领自持 bizType: 合法来源放行, 伪造/停用/未生效/商品不全拦截, 其他类型零影响;
 * 取消/售后挂点本期空实现放行</p>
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

    @Mock
    private AppMarketAppRepository appMarketAppRepository;
    @Mock
    private AppMarketAppGoodsRepository appMarketAppGoodsRepository;
    @Mock
    private AppMarketStoreGoodsApi appMarketStoreGoodsApi;

    @InjectMocks
    private AppMarketOrderBizExt appMarketOrderBizExt;

    @BeforeEach
    void setUp() {
        when(appMarketAppGoodsRepository.listByAppId(APP_ID)).thenReturn(List.of(goodsRow(SPU_GOODS_ID)));
        when(appMarketStoreGoodsApi.spuGoodsIdsByStoreGoodsIds(List.of(STORE_GOODS_ID)))
                .thenReturn(List.of(SPU_GOODS_ID));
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
        when(appMarketStoreGoodsApi.spuGoodsIdsByStoreGoodsIds(anyList())).thenReturn(List.of());

        assertThrows(BusinessException.class, () -> appMarketOrderBizExt.preCreateCheck(validCommand()));
    }

    @Test
    @DisplayName("取消与售后挂点空实现放行")
    void cancelAndRefund_passThrough() {
        assertDoesNotThrow(() -> appMarketOrderBizExt.preCancelCheck(null));
        assertDoesNotThrow(() -> appMarketOrderBizExt.preRefundCheck(null, null));

        verifyNoInteractions(appMarketAppRepository, appMarketAppGoodsRepository, appMarketStoreGoodsApi);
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

    private AppMarketAppGoodsDTO goodsRow(Long goodsId) {
        AppMarketAppGoodsDTO row = new AppMarketAppGoodsDTO();
        row.setAppId(APP_ID);
        row.setGoodsId(goodsId);
        return row;
    }

    private static LocalDateTime hoursAgo(long hours) {
        return LocalDateTime.now().minusHours(hours);
    }
}
