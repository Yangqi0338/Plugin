package com.newzkl.platform.plugin.activity.application;

import com.newzkl.platform.plugin.activity.domain.service.CciActivityDomain;
import com.newzkl.platform.base.biz.market.facade.model.CciActivitySnapshotRpcVO;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderCheckRpcQuery;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityAggregateDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityGoodsDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciRefundFlags;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * CciActivityProvider 下单校验出参契约测试
 *
 * @author noah
 */
@DisplayName("CCI 活动下单校验快照")
@ExtendWith(MockitoExtension.class)
class CciActivityProviderTest {

    @Mock
    private CciActivityDomain cciActivityDomain;

    @InjectMocks
    private CciActivityProvider provider;

    private CciOrderCheckRpcQuery query(List<Long> goodsIds) {
        CciOrderCheckRpcQuery query = new CciOrderCheckRpcQuery();
        query.setActivityId(1L);
        query.setGoodsIds(goodsIds);
        return query;
    }

    private CciActivityAggregateDTO runningAggregate() {
        CciActivityDTO activity = new CciActivityDTO();
        activity.setId(1L);
        activity.setActivityNo("CCA20261125001");
        activity.setName("邀请分佣活动");
        activity.setSettleNode(CciActivityEnum.SettleNode.PAY_FINISH);
        activity.setRefundFlags(new CciRefundFlags());
        activity.getRefundFlags().setNoCancel(true);
        activity.getRefundFlags().setNoRefundOnly(false);
        activity.getRefundFlags().setNoExchange(false);
        activity.getRefundFlags().setNoReturnRefund(true);
        CciActivityAggregateDTO aggregate = new CciActivityAggregateDTO();
        aggregate.setActivity(activity);
        return aggregate;
    }

    /**
     * 构造活动有效商品行
     *
     * @param goodsId 铺货 SPU 行 ID (store_goods 主键)
     * @return 活动商品 DTO
     */
    private CciActivityGoodsDTO goodsRow(Long goodsId) {
        CciActivityGoodsDTO row = new CciActivityGoodsDTO();
        row.setActivityId(1L);
        row.setGoodsId(goodsId);
        return row;
    }

    @Test
    @DisplayName("活动不可用: usable=false 其余字段为空")
    void checkAndSnapshot_unusable() {
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(null);
        when(cciActivityDomain.usableAt(any(), any())).thenReturn(false);

        CciActivitySnapshotRpcVO vo = provider.checkAndSnapshot(query(List.of(100L)));

        assertFalse(vo.getUsable());
        assertNull(vo.getActivityNo());
        assertNull(vo.getValidGoodsIds());
    }

    @Test
    @DisplayName("活动可用: 回填摘要/结算节点/售后限制项, 铺货行取交集")
    void checkAndSnapshot_usable_fillFields() {
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(runningAggregate());
        when(cciActivityDomain.usableAt(any(), any())).thenReturn(true);
        when(cciActivityDomain.listGoods(1L)).thenReturn(List.of(goodsRow(100L), goodsRow(200L)));

        CciActivitySnapshotRpcVO vo = provider.checkAndSnapshot(query(List.of(200L, 300L)));

        assertTrue(vo.getUsable());
        assertEquals("CCA20261125001", vo.getActivityNo());
        assertEquals("邀请分佣活动", vo.getActivityName());
        assertEquals(CciActivityEnum.SettleNode.PAY_FINISH, vo.getSettleNode());
        assertEquals(List.of(CciActivityEnum.RefundFlag.NO_CANCEL, CciActivityEnum.RefundFlag.NO_RETURN_REFUND),
                vo.getRefundLimitList());
        assertEquals(List.of(200L), vo.getValidGoodsIds());
    }

    @Test
    @DisplayName("铺货行无交集或为空: validGoodsIds 返回空集")
    void checkAndSnapshot_goodsNoIntersection_empty() {
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(runningAggregate());
        when(cciActivityDomain.usableAt(any(), any())).thenReturn(true);
        when(cciActivityDomain.listGoods(1L)).thenReturn(List.of(goodsRow(100L)));

        assertEquals(List.of(), provider.checkAndSnapshot(query(List.of(999L))).getValidGoodsIds());
        assertEquals(List.of(), provider.checkAndSnapshot(query(null)).getValidGoodsIds());
    }

    @Test
    @DisplayName("存量行 goodsId 为空: 不参与交集判定 (严格按铺货行匹配)")
    void checkAndSnapshot_nullGoodsIdRow_excluded() {
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(runningAggregate());
        when(cciActivityDomain.usableAt(any(), any())).thenReturn(true);
        when(cciActivityDomain.listGoods(1L)).thenReturn(List.of(goodsRow(null)));

        assertEquals(List.of(), provider.checkAndSnapshot(query(List.of(100L))).getValidGoodsIds());
    }

    @Test
    @DisplayName("售后限制未配置: 限制项集合为空视为无限制")
    void checkAndSnapshot_noFlags_null() {
        CciActivityAggregateDTO aggregate = runningAggregate();
        aggregate.getActivity().setRefundFlags(null);
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(aggregate);
        when(cciActivityDomain.usableAt(any(), any())).thenReturn(true);
        when(cciActivityDomain.listGoods(1L)).thenReturn(List.of());

        CciActivitySnapshotRpcVO vo = provider.checkAndSnapshot(query(List.of(100L)));

        assertTrue(vo.getUsable());
        assertEquals(List.of(), vo.getRefundLimitList());
        assertEquals(List.of(), vo.getValidGoodsIds());
    }

    @Test
    @DisplayName("新类型活动不进入分销下单快照")
    void checkAndSnapshot_partnerActivity_unusable() {
        CciActivityAggregateDTO aggregate = runningAggregate();
        aggregate.getActivity().setType(CciActivityEnum.Type.PARTNER);
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(aggregate);
        when(cciActivityDomain.usableAt(any(), any())).thenReturn(true);

        CciActivitySnapshotRpcVO vo = provider.checkAndSnapshot(query(List.of(100L)));

        assertFalse(vo.getUsable());
        assertNull(vo.getActivityNo());
    }
}
