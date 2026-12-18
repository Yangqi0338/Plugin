package com.newzkl.platform.plugin.activity.domain.service;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityOrderRelationDTO;

import java.util.List;

/**
 * CCI 活动订单关联领域服务
 *
 * @author noah
 */
public interface CciActivityOrderRelationDomain {

    /**
     * 绑定订单活动关联数据 (幂等)
     *
     * <p>支付成功事件调用; 同 orderId 已存在记录时跳过, 非空字段收敛补写, 不抛异常;
     * 首建标记供月账单实时累加使用 (仅首建事件累加, 重复事件不重复计数)</p>
     *
     * @param dto 关联数据
     * @return true = 首建成功, false = 记录已存在走补写 (重复事件/并发竞态)
     */
    boolean bind(CciActivityOrderRelationDTO dto);

    /**
     * 回填分佣总额 (分佣发放后回填, 幂等可重复覆盖)
     *
     * @param orderId 订单ID
     * @param commissionBalanceTotal 分佣余额总额
     * @param commissionCciTotal 分佣 CCI 总个数
     */
    void updateCommissionTotal(Long orderId, Money commissionBalanceTotal, Money commissionCciTotal);

    /**
     * 按订单 ID 集批量查关联数据
     *
     * @param orderIds 订单ID集, 空集合返回空集
     * @return 关联数据列表, 无记录返回空列表
     */
    List<CciActivityOrderRelationDTO> listByOrderIds(List<Long> orderIds);
}
