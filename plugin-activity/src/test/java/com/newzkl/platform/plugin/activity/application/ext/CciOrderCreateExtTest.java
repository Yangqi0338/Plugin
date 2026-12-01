package com.newzkl.platform.plugin.activity.application.ext;

import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.ext.OrderCreateExt;
import com.newzkl.platform.base.biz.order.model.req.OrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.req.OrderItemCommand;
import com.newzkl.platform.base.biz.market.facade.model.CciActivitySnapshotRpcVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.plugin.activity.application.service.CciActivityCheckService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CCI 分销活动订单创建扩展点测试
 *
 * <p>覆盖预下单前置校验矩阵(普通单零影响/换码空/活动不可用/商品不在活动/校验通过放行);
 * 铺货行换码 goods_id 在插件侧完成 (Base 只透传建单命令);
 * 订单与活动的关联绑定不走创建链, 统一挪支付成功回调事件 (CciCommissionDomain)</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("CCI 分销活动订单创建扩展点")
class CciOrderCreateExtTest {

    /** 活动ID */
    private static final Long ACTIVITY_ID = 3001L;
    /** 铺货行ID (store_goods 主键, 订单商品 storeGoodsId) */
    private static final Long STORE_GOODS_ID = 1L;
    /** 铺货 goods_id (store_goods.goods_id, 与活动商品落库 goodsId 同源) */
    private static final Long GOODS_ID = 9101L;

    @Mock
    private CciActivityCheckService cciActivityCheckService;
    @Mock
    private GoodsApi goodsApi;

    @InjectMocks
    private CciOrderCreateExt ext;

    @Test
    @DisplayName("① 普通单(activityId 空): 直接放行, 不换码不触发活动校验")
    void shouldSkipWhenActivityIdNull() {
        assertDoesNotThrow(() -> ext.preOrderCheck(command(null, null)));
        verify(goodsApi, never()).storeGoodsByIds(anyList());
        verify(cciActivityCheckService, never()).checkAndSnapshot(any(), any());
    }

    @Test
    @DisplayName("② 换码 goods_id 全空(行缺失或换不出码): 拒绝")
    void shouldRejectWhenGoodsIdsEmpty() {
        StoreGoodsDetailRpcVO row = new StoreGoodsDetailRpcVO();
        when(goodsApi.storeGoodsByIds(List.of(STORE_GOODS_ID))).thenReturn(List.of(row));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> ext.preOrderCheck(command(ACTIVITY_ID, STORE_GOODS_ID)));
        assertEquals("部分商品不在CCI分销活动内", ex.getMessage());
        verify(cciActivityCheckService, never()).checkAndSnapshot(any(), any());
    }

    @Test
    @DisplayName("③ 活动不可用: 拒绝")
    void shouldRejectWhenActivityUnusable() {
        givenRecoded();
        when(cciActivityCheckService.checkAndSnapshot(ACTIVITY_ID, List.of(GOODS_ID)))
                .thenReturn(snapshot(false, List.of()));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> ext.preOrderCheck(command(ACTIVITY_ID, STORE_GOODS_ID)));
        assertEquals("CCI分销活动不可用或已结束", ex.getMessage());
    }

    @Test
    @DisplayName("④ 商品不在活动有效商品集内: 拒绝")
    void shouldRejectWhenGoodsNotInActivity() {
        givenRecoded();
        when(cciActivityCheckService.checkAndSnapshot(ACTIVITY_ID, List.of(GOODS_ID)))
                .thenReturn(snapshot(true, List.of(9999L)));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> ext.preOrderCheck(command(ACTIVITY_ID, STORE_GOODS_ID)));
        assertEquals("部分商品不在CCI分销活动内", ex.getMessage());
    }

    @Test
    @DisplayName("⑤ 校验通过: 直接放行 (快照不回填预下单, 关联绑定走支付成功事件)")
    void shouldPassWhenCheckPassed() {
        givenRecoded();
        CciActivitySnapshotRpcVO vo = snapshot(true, List.of(GOODS_ID));
        when(cciActivityCheckService.checkAndSnapshot(ACTIVITY_ID, List.of(GOODS_ID))).thenReturn(vo);

        assertDoesNotThrow(() -> ext.preOrderCheck(command(ACTIVITY_ID, STORE_GOODS_ID)));
        verify(cciActivityCheckService).checkAndSnapshot(ACTIVITY_ID, List.of(GOODS_ID));
    }

    /**
     * mock 铺货行换码命中 goods_id
     */
    private void givenRecoded() {
        StoreGoodsDetailRpcVO row = new StoreGoodsDetailRpcVO();
        row.setGoodsId(GOODS_ID);
        when(goodsApi.storeGoodsByIds(List.of(STORE_GOODS_ID))).thenReturn(List.of(row));
    }

    /**
     * 构造快照 VO
     *
     * @param usable        是否可用
     * @param validGoodsIds 活动内有效商品 goods_id 集
     * @return 快照 VO
     */
    private CciActivitySnapshotRpcVO snapshot(boolean usable, List<Long> validGoodsIds) {
        CciActivitySnapshotRpcVO vo = new CciActivitySnapshotRpcVO();
        vo.setUsable(usable);
        vo.setActivityId(ACTIVITY_ID);
        vo.setValidGoodsIds(validGoodsIds);
        return vo;
    }

    /**
     * 构造建单命令
     *
     * @param activityId    活动ID, 可空
     * @param storeGoodsId  铺货行主键, 可空 (普通单场景)
     * @return 建单命令
     */
    private OrderCreateCommand command(Long activityId, Long storeGoodsId) {
        OrderCreateCommand command = new OrderCreateCommand();
        command.setActivityId(activityId);
        command.setOrderType(OrderEnum.OrderType.MEMBER);
        if (storeGoodsId != null) {
            OrderItemCommand item = new OrderItemCommand();
            item.setStoreGoodsId(storeGoodsId);
            command.setOrderGoodsList(List.of(item));
        }
        return command;
    }
}
