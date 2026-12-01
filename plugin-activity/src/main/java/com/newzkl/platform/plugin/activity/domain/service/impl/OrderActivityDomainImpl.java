package com.newzkl.platform.plugin.activity.domain.service.impl;

import com.newzkl.platform.plugin.activity.domain.adapt.repository.OrderActivityRepository;
import com.newzkl.platform.plugin.activity.domain.service.OrderActivityDomain;
import com.newzkl.platform.plugin.activity.model.dto.OrderActivityDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 活动订单关联领域服务实现
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class OrderActivityDomainImpl implements OrderActivityDomain {

    private final OrderActivityRepository orderActivityRepository;

    @Override
    public void bind(OrderActivityDTO dto) {
        // 幂等守卫: 同订单已绑定 (重复事件/重试) 不重复插入, 非空字段收敛补写
        // (支付事件补快照 结算节点/售后限制, 组合支付扣款回补补 cciPayAmount, 竞态双方谁先到都收敛完整)
        if (orderActivityRepository.byOrderId(dto.getOrderId()) != null) {
            patch(dto);
            return;
        }
        try {
            orderActivityRepository.create(dto);
        } catch (DuplicateKeyException e) {
            // 并发首绑撞 uk_order_id: 对方已插入, 本调用按幂等吞掉并转补齐更新
            patch(dto);
        }
    }

    /**
     * 已存在记录的非空补写
     *
     * @param dto 补写数据 (仅消费非空字段)
     */
    private void patch(OrderActivityDTO dto) {
        if (dto.getSettleNode() != null || dto.getRefundLimitList() != null) {
            orderActivityRepository.updateSnapshot(dto.getOrderId(), dto.getSettleNode(), dto.getRefundLimitList());
        }
        if (dto.getCciPayAmount() != null) {
            orderActivityRepository.updateCciPayAmount(dto.getOrderId(), dto.getCciPayAmount());
        }
    }

    @Override
    public List<OrderActivityDTO> listByOrderIds(List<Long> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            return List.of();
        }
        return orderActivityRepository.listByOrderIds(orderIds);
    }
}
