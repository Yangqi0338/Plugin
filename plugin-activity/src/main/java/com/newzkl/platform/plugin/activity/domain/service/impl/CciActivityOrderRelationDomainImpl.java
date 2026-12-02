package com.newzkl.platform.plugin.activity.domain.service.impl;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciActivityOrderRelationRepository;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityOrderRelationDomain;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityOrderRelationDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * CCI 活动订单关联领域服务实现
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class CciActivityOrderRelationDomainImpl implements CciActivityOrderRelationDomain {

    private final CciActivityOrderRelationRepository cciActivityOrderRelationRepository;

    @Override
    public boolean bind(CciActivityOrderRelationDTO dto) {
        // 幂等守卫: 同订单已绑定 (重复事件/重试) 不重复插入, 非空字段收敛补写
        // (支付事件补活动快照与支付快照, 组合支付扣款回补竞态双方谁先到都收敛完整)
        if (cciActivityOrderRelationRepository.byOrderId(dto.getOrderId()) != null) {
            patch(dto);
            return false;
        }
        try {
            cciActivityOrderRelationRepository.create(dto);
            return true;
        } catch (DuplicateKeyException e) {
            // 并发首绑撞 uk_order_id: 对方已插入, 本调用按幂等吞掉并转补齐更新
            patch(dto);
            return false;
        }
    }

    /**
     * 已存在记录的非空补写
     *
     * @param dto 补写数据 (仅消费非空字段)
     */
    private void patch(CciActivityOrderRelationDTO dto) {
        if (dto.getSettleNode() != null || dto.getRefundLimitList() != null) {
            cciActivityOrderRelationRepository.updateSnapshot(dto.getOrderId(), dto.getSettleNode(), dto.getRefundLimitList());
        }
        if (dto.getReporterAccountId() != null || dto.getPayAmount() != null
                || dto.getBalancePayAmount() != null || dto.getCciPayAmount() != null) {
            cciActivityOrderRelationRepository.updatePayment(dto.getOrderId(), dto.getReporterAccountId(),
                    dto.getPayAmount(), dto.getBalancePayAmount(), dto.getCciPayAmount());
        }
        if (dto.getGoodsAmount() != null || dto.getSpuId() != null) {
            cciActivityOrderRelationRepository.updateRevenueSnapshot(dto.getOrderId(), dto.getGoodsAmount(), dto.getSpuId());
        }
    }

    @Override
    public void updateCommissionTotal(Long orderId, Money commissionBalanceTotal, Money commissionCciTotal) {
        cciActivityOrderRelationRepository.updateCommissionTotal(orderId, commissionBalanceTotal, commissionCciTotal);
    }

    @Override
    public List<CciActivityOrderRelationDTO> listByOrderIds(List<Long> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            return List.of();
        }
        return cciActivityOrderRelationRepository.listByOrderIds(orderIds);
    }
}
