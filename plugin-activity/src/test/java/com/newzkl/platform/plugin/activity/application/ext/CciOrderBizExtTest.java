package com.newzkl.platform.plugin.activity.application.ext;

import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.ext.OrderBizExt;
import com.newzkl.platform.base.biz.order.model.req.OrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.req.OrderItemCommand;
import com.newzkl.platform.base.biz.order.model.req.RefundCommand;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.biz.market.facade.model.CciActivitySnapshotRpcVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.plugin.activity.application.service.CciActivityCheckService;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityOrderRelationDomain;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityOrderRelationDTO;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * CCI 分销活动订单业务扩展点测试
 *
 * <p>覆盖创建挂点前置校验矩阵(普通单零影响/换码空/活动不可用/商品不在活动/校验通过放行)
 * 与取消/退款挂点售后限制拦截(禁取消/禁仅退款/禁退货退款/类型不匹配放行/普通单放行);
 * 铺货行换码 goods_id 在插件侧完成 (Base 只透传建单命令);
 * 订单与活动的关联绑定不走这些链路, 统一挪支付成功回调事件 (CciCommissionDomain)</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("CCI 分销活动订单业务扩展点")
class CciOrderBizExtTest {

    /** 活动ID */
    private static final Long ACTIVITY_ID = 3001L;
    /** 铺货行ID (store_goods 主键, 订单商品 storeGoodsId) */
    private static final Long STORE_GOODS_ID = 1L;
    /** 铺货 goods_id (store_goods.goods_id, 与活动商品落库 goodsId 同源) */
    private static final Long GOODS_ID = 9101L;
    /** 订单ID */
    private static final Long ORDER_ID = 88001L;

    @Mock
    private CciActivityCheckService cciActivityCheckService;
    @Mock
    private CciActivityOrderRelationDomain cciActivityOrderRelationDomain;
    @Mock
    private GoodsApi goodsApi;

    @InjectMocks
    private CciOrderBizExt ext;

    // ---------- preCreateCheck ----------

    @Test
    @DisplayName("① 创建·普通单(activityId 空): 直接放行, 不换码不触发活动校验")
    void shouldSkipCreateCheckWhenActivityIdNull() {
        assertDoesNotThrow(() -> ext.preCreateCheck(command(null, null)));
        verify(goodsApi, never()).storeGoodsByIds(anyList());
        verify(cciActivityCheckService, never()).checkAndSnapshot(any(), any());
    }

    @Test
    @DisplayName("② 创建·换码 goods_id 全空(行缺失或换不出码): 拒绝")
    void shouldRejectCreateCheckWhenGoodsIdsEmpty() {
        StoreGoodsDetailRpcVO row = new StoreGoodsDetailRpcVO();
        when(goodsApi.storeGoodsByIds(List.of(STORE_GOODS_ID))).thenReturn(List.of(row));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> ext.preCreateCheck(command(ACTIVITY_ID, STORE_GOODS_ID)));
        assertEquals("部分商品不在CCI分销活动内", ex.getMessage());
        verify(cciActivityCheckService, never()).checkAndSnapshot(any(), any());
    }

    @Test
    @DisplayName("③ 创建·活动不可用: 拒绝")
    void shouldRejectCreateCheckWhenActivityUnusable() {
        givenRecoded();
        when(cciActivityCheckService.checkAndSnapshot(ACTIVITY_ID, List.of(GOODS_ID)))
                .thenReturn(snapshot(false, List.of()));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> ext.preCreateCheck(command(ACTIVITY_ID, STORE_GOODS_ID)));
        assertEquals("CCI分销活动不可用或已结束", ex.getMessage());
    }

    @Test
    @DisplayName("④ 创建·商品不在活动有效商品集内: 拒绝")
    void shouldRejectCreateCheckWhenGoodsNotInActivity() {
        givenRecoded();
        when(cciActivityCheckService.checkAndSnapshot(ACTIVITY_ID, List.of(GOODS_ID)))
                .thenReturn(snapshot(true, List.of(9999L)));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> ext.preCreateCheck(command(ACTIVITY_ID, STORE_GOODS_ID)));
        assertEquals("部分商品不在CCI分销活动内", ex.getMessage());
    }

    @Test
    @DisplayName("⑤ 创建·校验通过: 直接放行 (快照不回填预下单, 关联绑定走支付成功事件)")
    void shouldPassCreateCheckWhenCheckPassed() {
        givenRecoded();
        CciActivitySnapshotRpcVO vo = snapshot(true, List.of(GOODS_ID));
        when(cciActivityCheckService.checkAndSnapshot(ACTIVITY_ID, List.of(GOODS_ID))).thenReturn(vo);

        assertDoesNotThrow(() -> ext.preCreateCheck(command(ACTIVITY_ID, STORE_GOODS_ID)));
        verify(cciActivityCheckService).checkAndSnapshot(ACTIVITY_ID, List.of(GOODS_ID));
    }

    // ---------- preCancelCheck ----------

    @Test
    @DisplayName("⑥ 取消·快照含 NO_CANCEL: 拒绝取消")
    void shouldRejectCancelWhenNoCancelLimited() {
        givenRelation(List.of(CciActivityEnum.RefundFlag.NO_CANCEL));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> ext.preCancelCheck(orderRes()));
        assertEquals("该订单参与的活动不支持取消", ex.getMessage());
    }

    @Test
    @DisplayName("⑦ 取消·快照限制不含 NO_CANCEL: 放行")
    void shouldPassCancelWhenNotNoCancelLimited() {
        givenRelation(List.of(CciActivityEnum.RefundFlag.NO_REFUND_ONLY));

        assertDoesNotThrow(() -> ext.preCancelCheck(orderRes()));
    }

    @Test
    @DisplayName("⑧ 取消·普通单(无活动标记): 放行且不读关联")
    void shouldPassCancelWhenNormalOrder() {
        OrderRes orderRes = orderRes();
        orderRes.setExtColumn2(null);

        assertDoesNotThrow(() -> ext.preCancelCheck(orderRes));
        verifyNoInteractions(cciActivityOrderRelationDomain);
    }

    @Test
    @DisplayName("⑨ 取消·活动单无关联记录: 放行")
    void shouldPassCancelWhenNoRelation() {
        when(cciActivityOrderRelationDomain.listByOrderIds(anyList())).thenReturn(List.of());

        assertDoesNotThrow(() -> ext.preCancelCheck(orderRes()));
    }

    // ---------- preRefundCheck ----------

    @Test
    @DisplayName("⑩ 退款·快照含 NO_REFUND_ONLY: 仅退款被拦截")
    void shouldRejectRefundOnlyWhenLimited() {
        givenRelation(List.of(CciActivityEnum.RefundFlag.NO_REFUND_ONLY));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> ext.preRefundCheck(orderRes(), refundCommand(RefundEnum.RefundType.MONEY)));
        assertEquals("该订单参与的活动不支持仅退款", ex.getMessage());
    }

    @Test
    @DisplayName("⑪ 退款·快照含 NO_RETURN_REFUND: 退货退款被拦截")
    void shouldRejectReturnRefundWhenLimited() {
        givenRelation(List.of(CciActivityEnum.RefundFlag.NO_RETURN_REFUND));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> ext.preRefundCheck(orderRes(), refundCommand(RefundEnum.RefundType.MONEY_GOODS)));
        assertEquals("该订单参与的活动不支持退货退款", ex.getMessage());
    }

    @Test
    @DisplayName("⑫ 退款·类型不匹配放行: 仅禁仅退款时退货退款不拦截")
    void shouldPassRefundWhenLimitNotMatchRefundType() {
        givenRelation(List.of(CciActivityEnum.RefundFlag.NO_REFUND_ONLY));

        assertDoesNotThrow(() -> ext.preRefundCheck(orderRes(), refundCommand(RefundEnum.RefundType.MONEY_GOODS)));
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
     * mock 订单关联快照
     *
     * @param refundLimitList 售后限制项快照
     */
    private void givenRelation(List<CciActivityEnum.RefundFlag> refundLimitList) {
        CciActivityOrderRelationDTO dto = new CciActivityOrderRelationDTO();
        dto.setOrderId(ORDER_ID);
        dto.setActivityId(ACTIVITY_ID);
        dto.setRefundLimitList(refundLimitList);
        when(cciActivityOrderRelationDomain.listByOrderIds(anyList())).thenReturn(List.of(dto));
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

    /**
     * 构造活动单订单聚合 (ext_column2 携活动标记)
     */
    private OrderRes orderRes() {
        OrderRes orderRes = new OrderRes();
        orderRes.setId(ORDER_ID);
        orderRes.setExtColumn2(ACTIVITY_ID);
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
        command.setOrderNo("O202612020000000001");
        return command;
    }
}
