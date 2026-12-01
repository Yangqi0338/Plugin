package com.newzkl.platform.plugin.activity.domain.adapt.api;

import com.newzkl.platform.plugin.activity.model.dto.CciCommissionOrderDTO;
import com.newzkl.platform.base.common.core.model.money.Money;

import java.util.List;

/**
 * 订单域跨服务出站端口 (outbound port)
 *
 * <p>分佣消费侧取订单分佣基础信息、按结算单反查订单、回填分佣总额</p>
 *
 * @author noah
 */
public interface OrderApi {

    /**
     * 按订单主键查分佣基础信息
     *
     * @param orderId 订单主键
     * @return 分佣基础信息, 订单不存在返回 null
     */
    CciCommissionOrderDTO commissionBase(Long orderId);

    /**
     * 按结算单主键反查订单主键集
     *
     * <p>结算完成事件为供应商月度聚合维度, 分佣侧经此展开为订单维度</p>
     *
     * @param settleRecordId 结算单主键
     * @return 订单主键集 (去重), 无归属订单返回空集
     */
    List<Long> orderIdsBySettleRecord(Long settleRecordId);

    /**
     * 回填订单分佣总额
     *
     * <p>幂等可重复覆盖, 订单不存在静默返回</p>
     *
     * @param orderNo      交易单号
     * @param balanceTotal 分佣余额总额
     * @param cciTotal     分佣 CCI 总额
     */
    void recordCommission(String orderNo, Money balanceTotal, Money cciTotal);
}
