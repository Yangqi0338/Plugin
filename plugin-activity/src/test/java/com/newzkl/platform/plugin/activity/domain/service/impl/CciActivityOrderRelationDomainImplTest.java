package com.newzkl.platform.plugin.activity.domain.service.impl;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciActivityOrderRelationRepository;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityOrderRelationDTO;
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
 * CCI 活动订单关联领域服务测试
 *
 * <p>覆盖绑定非空补写幂等 (重复事件/重试不重复插入, 非空字段收敛补齐) 与按订单批量读取 (无记录空集) 语义</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
class CciActivityOrderRelationDomainImplTest {

    private static final Long ORDER_ID = 88001L;
    private static final Long ACTIVITY_ID = 31L;
    private static final Long REPORTER = 9000L;
    private static final Money PAY = Money.of("100.00");
    private static final Money BALANCE_PAY = Money.of("40.00");
    private static final Money CCI_PAY = Money.of("6.00");

    @Mock
    private CciActivityOrderRelationRepository cciActivityOrderRelationRepository;

    @InjectMocks
    private CciActivityOrderRelationDomainImpl cciActivityOrderRelationDomain;

    private CciActivityOrderRelationDTO dto(Long orderId) {
        CciActivityOrderRelationDTO dto = new CciActivityOrderRelationDTO();
        dto.setOrderId(orderId);
        dto.setActivityId(ACTIVITY_ID);
        dto.setReporterAccountId(REPORTER);
        dto.setPayAmount(PAY);
        dto.setBalancePayAmount(BALANCE_PAY);
        dto.setCciPayAmount(CCI_PAY);
        dto.setSettleNode(CciActivityEnum.SettleNode.PAY_FINISH);
        dto.setRefundLimitList(List.of(CciActivityEnum.RefundFlag.NO_CANCEL));
        return dto;
    }

    // ---------- bind ----------

    @Test
    @DisplayName("bind 新订单: 不存在记录时插入, 落库数据与入参一致")
    void bindInsertsWhenAbsent() {
        CciActivityOrderRelationDTO input = dto(ORDER_ID);
        when(cciActivityOrderRelationRepository.byOrderId(ORDER_ID)).thenReturn(null);

        cciActivityOrderRelationDomain.bind(input);

        ArgumentCaptor<CciActivityOrderRelationDTO> captor = ArgumentCaptor.forClass(CciActivityOrderRelationDTO.class);
        verify(cciActivityOrderRelationRepository).create(captor.capture());
        assertSame(input, captor.getValue());
    }

    @Test
    @DisplayName("bind 已存在且快照非空: 不重复插入, 非空补写快照 (支付事件重复到达收敛完整)")
    void bindPatchesSnapshotWhenExists() {
        when(cciActivityOrderRelationRepository.byOrderId(ORDER_ID)).thenReturn(dto(ORDER_ID));
        CciActivityOrderRelationDTO patch = dto(ORDER_ID);
        patch.setReporterAccountId(null);
        patch.setPayAmount(null);
        patch.setBalancePayAmount(null);
        patch.setCciPayAmount(null);

        cciActivityOrderRelationDomain.bind(patch);

        verify(cciActivityOrderRelationRepository, never()).create(any());
        verify(cciActivityOrderRelationRepository).updateSnapshot(ORDER_ID,
                CciActivityEnum.SettleNode.PAY_FINISH, List.of(CciActivityEnum.RefundFlag.NO_CANCEL));
        verify(cciActivityOrderRelationRepository, never()).updatePayment(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("bind 已存在且带支付快照: 不重复插入, 非空补齐支付快照 (组合支付回补竞态收敛)")
    void bindPatchesPaymentWhenExists() {
        when(cciActivityOrderRelationRepository.byOrderId(ORDER_ID)).thenReturn(dto(ORDER_ID));
        CciActivityOrderRelationDTO patch = dto(ORDER_ID);
        patch.setSettleNode(null);
        patch.setRefundLimitList(null);

        cciActivityOrderRelationDomain.bind(patch);

        verify(cciActivityOrderRelationRepository, never()).create(any());
        verify(cciActivityOrderRelationRepository).updatePayment(ORDER_ID, REPORTER, PAY, BALANCE_PAY, CCI_PAY);
        verify(cciActivityOrderRelationRepository, never()).updateSnapshot(any(), any(), any());
    }

    @Test
    @DisplayName("bind 已存在且快照与支付快照全空: 纯幂等跳过, 不触发任何更新")
    void bindSkipsUpdateWhenPatchAllAbsent() {
        when(cciActivityOrderRelationRepository.byOrderId(ORDER_ID)).thenReturn(dto(ORDER_ID));
        CciActivityOrderRelationDTO patch = new CciActivityOrderRelationDTO();
        patch.setOrderId(ORDER_ID);
        patch.setActivityId(ACTIVITY_ID);

        cciActivityOrderRelationDomain.bind(patch);

        verify(cciActivityOrderRelationRepository, never()).create(any());
        verify(cciActivityOrderRelationRepository, never()).updatePayment(any(), any(), any(), any(), any());
        verify(cciActivityOrderRelationRepository, never()).updateSnapshot(any(), any(), any());
    }

    @Test
    @DisplayName("bind 并发首绑撞唯一键: 捕获重复键按幂等吞掉, 带支付快照时转补齐更新")
    void bindSwallowsDuplicateKeyAndPatchesPayment() {
        when(cciActivityOrderRelationRepository.byOrderId(ORDER_ID)).thenReturn(null);
        when(cciActivityOrderRelationRepository.create(any()))
                .thenThrow(new org.springframework.dao.DuplicateKeyException("uk_order_id"));

        CciActivityOrderRelationDTO patch = new CciActivityOrderRelationDTO();
        patch.setOrderId(ORDER_ID);
        patch.setCciPayAmount(CCI_PAY);

        assertDoesNotThrow(() -> cciActivityOrderRelationDomain.bind(patch));

        verify(cciActivityOrderRelationRepository).updatePayment(ORDER_ID, null, null, null, CCI_PAY);
    }

    // ---------- updateCommissionTotal ----------

    @Test
    @DisplayName("回填分佣总额: 委派仓储按订单主键覆盖写")
    void updateCommissionTotalDelegatesToRepository() {
        cciActivityOrderRelationDomain.updateCommissionTotal(ORDER_ID, PAY, CCI_PAY);

        verify(cciActivityOrderRelationRepository).updateCommissionTotal(ORDER_ID, PAY, CCI_PAY);
    }

    // ---------- listByOrderIds ----------

    @Test
    @DisplayName("list 按订单 ID 集读取, 返回仓储结果原样")
    void listMapsByOrderIds() {
        List<CciActivityOrderRelationDTO> records = List.of(dto(ORDER_ID), dto(88002L));
        when(cciActivityOrderRelationRepository.listByOrderIds(List.of(ORDER_ID, 88002L))).thenReturn(records);

        List<CciActivityOrderRelationDTO> result = cciActivityOrderRelationDomain.listByOrderIds(List.of(ORDER_ID, 88002L));

        assertEquals(2, result.size());
        assertSame(records.get(0), result.get(0));
        assertSame(records.get(1), result.get(1));
    }

    @Test
    @DisplayName("list 无记录返回空集不抛异常")
    void listReturnsEmptyWhenNoRecords() {
        when(cciActivityOrderRelationRepository.listByOrderIds(List.of(ORDER_ID))).thenReturn(List.of());

        List<CciActivityOrderRelationDTO> result = cciActivityOrderRelationDomain.listByOrderIds(List.of(ORDER_ID));

        assertTrue(result.isEmpty());
    }
}
