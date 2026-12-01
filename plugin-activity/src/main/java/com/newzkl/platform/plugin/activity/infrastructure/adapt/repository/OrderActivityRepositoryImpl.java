package com.newzkl.platform.plugin.activity.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.OrderActivityRepository;
import com.newzkl.platform.plugin.activity.infrastructure.dao.OrderActivityDAO;
import com.newzkl.platform.plugin.activity.infrastructure.entity.OrderActivityDO;
import com.newzkl.platform.plugin.activity.model.dto.OrderActivityDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.IEnumCommaListTypeHandler;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;

/**
 * 活动订单关联仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class OrderActivityRepositoryImpl extends RepositorySupport implements OrderActivityRepository {

    private final OrderActivityDAO orderActivityDAO;

    @Override
    public OrderActivityDTO byOrderId(Long orderId) {
        return TransferUtils.transfer(orderActivityDAO.selectOne(orderActivityDAO.getLw(orderId)), OrderActivityDTO.class);
    }

    @Override
    public int create(OrderActivityDTO dto) {
        OrderActivityDO entity = TransferUtils.transfer(dto, OrderActivityDO.class);
        orderActivityDAO.insert(entity);
        return 1;
    }

    @Override
    public int updateCciPayAmount(Long orderId, Money cciPayAmount) {
        LambdaUpdateWrapper<OrderActivityDO> wrapper = new LambdaUpdateWrapper<OrderActivityDO>()
                .eq(OrderActivityDO::getOrderId, orderId)
                .set(OrderActivityDO::getCciPayAmount, cciPayAmount);
        return orderActivityDAO.update(null, wrapper);
    }

    @Override
    public int updateSnapshot(Long orderId, CciActivityEnum.SettleNode settleNode, List<CciActivityEnum.RefundFlag> refundLimitList) {
        // 仅补写非空字段, 已落值不被覆盖 (组合支付回补与事件绑定竞态安全)
        LambdaUpdateWrapper<OrderActivityDO> wrapper = new LambdaUpdateWrapper<OrderActivityDO>()
                .eq(OrderActivityDO::getOrderId, orderId)
                .set(settleNode != null, OrderActivityDO::getSettleNode, settleNode)
                .set(refundLimitList != null, OrderActivityDO::getRefundLimitList, refundLimitList,
                        "typeHandler=" + IEnumCommaListTypeHandler.class.getName());
        return orderActivityDAO.update(null, wrapper);
    }

    @Override
    public List<OrderActivityDTO> listByOrderIds(List<Long> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<OrderActivityDO> entityList = orderActivityDAO.selectList(orderActivityDAO.getLwIn(orderIds));
        return TransferUtils.transfers(entityList, OrderActivityDTO.class);
    }
}
