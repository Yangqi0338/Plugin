package com.newzkl.platform.plugin.activity.domain.adapt.repository;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityOrderRelationDTO;

import java.util.List;

/**
 * CCI 活动订单关联仓储
 *
 * @author noah
 */
public interface CciActivityOrderRelationRepository {

    /**
     * 按订单 ID 查关联记录
     *
     * @param orderId 订单ID
     * @return 关联记录, 无则 null
     */
    CciActivityOrderRelationDTO byOrderId(Long orderId);

    /**
     * 新建关联记录
     *
     * @param dto 关联数据
     * @return 插入行数
     */
    int create(CciActivityOrderRelationDTO dto);

    /**
     * 补写支付快照 (仅更新非空字段, 组合支付回补与支付事件绑定竞态收敛)
     *
     * @param orderId 订单ID
     * @param reporterAccountId 下单人账号ID, 可空 (空不更新)
     * @param payAmount 组合支付总金额, 可空 (空不更新)
     * @param balancePayAmount 余额支付金额, 可空 (空不更新)
     * @param cciPayAmount CCI 支付金额, 可空 (空不更新)
     * @return 更新行数
     */
    int updatePayment(Long orderId, Long reporterAccountId, Money payAmount, Money balancePayAmount, Money cciPayAmount);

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
     * 回填分佣总额 (分佣发放后回填, 幂等可重复覆盖)
     *
     * @param orderId 订单ID
     * @param commissionBalanceTotal 分佣余额总额
     * @param commissionCciTotal 分佣 CCI 总个数
     * @return 更新行数
     */
    int updateCommissionTotal(Long orderId, Money commissionBalanceTotal, Money commissionCciTotal);

    /**
     * 按订单 ID 集批量查关联记录
     *
     * @param orderIds 订单ID集, 空集合返回空集
     * @return 关联记录列表, 无则空列表
     */
    List<CciActivityOrderRelationDTO> listByOrderIds(List<Long> orderIds);
}
