package com.newzkl.platform.plugin.activity.domain.adapt.repository;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.plugin.activity.model.dto.OrderActivityDTO;

import java.util.List;

/**
 * 活动订单关联仓储
 *
 * @author noah
 */
public interface OrderActivityRepository {

    /**
     * 按订单 ID 查关联记录
     *
     * @param orderId 订单ID
     * @return 关联记录, 无则 null
     */
    OrderActivityDTO byOrderId(Long orderId);

    /**
     * 新建关联记录
     *
     * @param dto 关联数据
     * @return 插入行数
     */
    int create(OrderActivityDTO dto);

    /**
     * 补齐 CCI 实扣金额 (组合支付扣款成功后回补)
     *
     * @param orderId 订单ID
     * @param cciPayAmount CCI 实扣金额
     * @return 更新行数
     */
    int updateCciPayAmount(Long orderId, Money cciPayAmount);

    /**
     * 补写活动快照 (支付成功事件绑定; 仅更新非空字段, 已落值不被覆盖)
     *
     * @param orderId 订单ID
     * @param settleNode 结算节点快照, 可空 (空不更新)
     * @param refundLimitList 售后限制项快照, 可空 (空不更新)
     * @return 更新行数
     */
    int updateSnapshot(Long orderId, CciActivityEnum.SettleNode settleNode, List<CciActivityEnum.RefundFlag> refundLimitList);

    /**
     * 按订单 ID 集批量查关联记录
     *
     * @param orderIds 订单ID集, 空集合返回空集
     * @return 关联记录列表, 无则空列表
     */
    List<OrderActivityDTO> listByOrderIds(List<Long> orderIds);
}
