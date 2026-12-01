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
        // 幂等守卫: 同订单已绑定 (重复事件/重试) 不重复插入;
        // 带 CCI 实扣的重复绑定 (组合支付扣款回补) 补齐 cciPayAmount, 其余快照字段以落库绑定为权威
        if (orderActivityRepository.byOrderId(dto.getOrderId()) != null) {
            if (dto.getCciPayAmount() != null) {
                orderActivityRepository.updateCciPayAmount(dto.getOrderId(), dto.getCciPayAmount());
            }
            return;
        }
        try {
            orderActivityRepository.create(dto);
        } catch (DuplicateKeyException e) {
            // 并发首绑撞 uk_order_id: 对方已插入, 本调用按幂等吞掉; 带 CCI 实扣 (组合支付回补) 时转补齐更新
            if (dto.getCciPayAmount() != null) {
                orderActivityRepository.updateCciPayAmount(dto.getOrderId(), dto.getCciPayAmount());
            }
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
