package com.newzkl.platform.plugin.activity.domain.service.impl;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.OrderActivityRepository;
import com.newzkl.platform.plugin.activity.model.dto.OrderActivityDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 活动订单关联领域服务测试
 *
 * <p>覆盖绑定非空补写幂等 (重复事件/重试不重复插入, 非空字段收敛补齐) 与按订单批量读取 (无记录空集) 语义</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
class OrderActivityDomainImplTest {

    private static final Long ORDER_ID = 88001L;
    private static final Long ACTIVITY_ID = 31L;
    private static final Money CCI_PAY = Money.of("6.00");

    @Mock
    private OrderActivityRepository orderActivityRepository;

    @InjectMocks
    private OrderActivityDomainImpl orderActivityDomain;

    private OrderActivityDTO dto(Long orderId) {
        OrderActivityDTO dto = new OrderActivityDTO();
        dto.setOrderId(orderId);
        dto.setActivityId(ACTIVITY_ID);
        dto.setSettleNode(CciActivityEnum.SettleNode.PAY_FINISH);
        dto.setRefundLimitList(List.of(CciActivityEnum.RefundFlag.NO_CANCEL));
        dto.setCciPayAmount(CCI_PAY);
        return dto;
    }

    // ---------- bind ----------

    @Test
    @DisplayName("bind 新订单: 不存在记录时插入, 落库数据与入参一致")
    void bindInsertsWhenAbsent() {
        OrderActivityDTO input = dto(ORDER_ID);
        when(orderActivityRepository.byOrderId(ORDER_ID)).thenReturn(null);

        orderActivityDomain.bind(input);

        ArgumentCaptor<OrderActivityDTO> captor = ArgumentCaptor.forClass(OrderActivityDTO.class);
        verify(orderActivityRepository).create(captor.capture());
        assertSame(input, captor.getValue());
    }

    @Test
    @DisplayName("bind 已存在且快照非空: 不重复插入, 非空补写快照 (支付事件重复到达收敛完整)")
    void bindPatchesSnapshotWhenExists() {
        when(orderActivityRepository.byOrderId(ORDER_ID)).thenReturn(dto(ORDER_ID));
        OrderActivityDTO patch = dto(ORDER_ID);
        patch.setCciPayAmount(null);

        orderActivityDomain.bind(patch);

        verify(orderActivityRepository, never()).create(any());
        verify(orderActivityRepository).updateSnapshot(ORDER_ID,
                CciActivityEnum.SettleNode.PAY_FINISH, List.of(CciActivityEnum.RefundFlag.NO_CANCEL));
        verify(orderActivityRepository, never()).updateCciPayAmount(any(), any());
    }

    @Test
    @DisplayName("bind 已存在且带 CCI 实扣: 不重复插入, 补齐更新 cciPayAmount (组合支付实扣回补)")
    void bindPatchesCciPayAmountWhenExists() {
        when(orderActivityRepository.byOrderId(ORDER_ID)).thenReturn(dto(ORDER_ID));
        OrderActivityDTO patch = dto(ORDER_ID);
        patch.setSettleNode(null);
        patch.setRefundLimitList(null);

        orderActivityDomain.bind(patch);

        verify(orderActivityRepository, never()).create(any());
        verify(orderActivityRepository).updateCciPayAmount(ORDER_ID, CCI_PAY);
        verify(orderActivityRepository, never()).updateSnapshot(any(), any(), any());
    }

    @Test
    @DisplayName("bind 已存在且快照与实扣全空: 纯幂等跳过, 不触发任何更新")
    void bindSkipsUpdateWhenPatchAllAbsent() {
        when(orderActivityRepository.byOrderId(ORDER_ID)).thenReturn(dto(ORDER_ID));
        OrderActivityDTO patch = new OrderActivityDTO();
        patch.setOrderId(ORDER_ID);
        patch.setActivityId(ACTIVITY_ID);

        orderActivityDomain.bind(patch);

        verify(orderActivityRepository, never()).create(any());
        verify(orderActivityRepository, never()).updateCciPayAmount(any(), any());
        verify(orderActivityRepository, never()).updateSnapshot(any(), any(), any());
    }

    @Test
    @DisplayName("bind 并发首绑撞唯一键: 捕获重复键按幂等吞掉, 带 CCI 实扣时转补齐更新")
    void bindSwallowsDuplicateKeyAndPatchesCciPayAmount() {
        when(orderActivityRepository.byOrderId(ORDER_ID)).thenReturn(null);
        when(orderActivityRepository.create(any()))
                .thenThrow(new org.springframework.dao.DuplicateKeyException("uk_order_id"));

        OrderActivityDTO patch = new OrderActivityDTO();
        patch.setOrderId(ORDER_ID);
        patch.setCciPayAmount(CCI_PAY);

        assertDoesNotThrow(() -> orderActivityDomain.bind(patch));

        verify(orderActivityRepository).updateCciPayAmount(ORDER_ID, CCI_PAY);
    }

    // ---------- listByOrderIds ----------

    @Test
    @DisplayName("list 按订单 ID 集读取, 返回仓储结果原样")
    void listMapsByOrderIds() {
        List<OrderActivityDTO> records = List.of(dto(ORDER_ID), dto(88002L));
        when(orderActivityRepository.listByOrderIds(List.of(ORDER_ID, 88002L))).thenReturn(records);

        List<OrderActivityDTO> result = orderActivityDomain.listByOrderIds(List.of(ORDER_ID, 88002L));

        assertEquals(2, result.size());
        assertSame(records.get(0), result.get(0));
        assertSame(records.get(1), result.get(1));
    }

    @Test
    @DisplayName("list 无记录返回空集不抛异常")
    void listReturnsEmptyWhenNoRecords() {
        when(orderActivityRepository.listByOrderIds(List.of(ORDER_ID))).thenReturn(List.of());

        List<OrderActivityDTO> result = orderActivityDomain.listByOrderIds(List.of(ORDER_ID));

        assertTrue(result.isEmpty());
    }
}
