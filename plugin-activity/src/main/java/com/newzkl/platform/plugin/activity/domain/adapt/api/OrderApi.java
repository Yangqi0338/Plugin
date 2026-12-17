package com.newzkl.platform.plugin.activity.domain.adapt.api;

import com.newzkl.platform.plugin.activity.model.dto.CciCommissionOrderDTO;
import com.newzkl.platform.base.common.core.model.money.Money;

import java.util.List;
import java.util.Set;

/**
 * 订单域跨服务出站端口 (outbound port)
 *
 * <p>分佣消费侧取订单分佣基础信息、按结算单反查订单</p>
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
     * 按会员账号查已购 (支付过) 的铺货行
     *
     * <p>活动商品卡「是否买过」角标用, 支付过即算退款不回退</p>
     *
     * @param accountId 会员账号ID
     * @param storeGoodsIdList 铺货 SPU 行 ID 集 (store_goods 主键)
     * @return 已购铺货行 ID 集 (入参子集), 无已购返回空集
     */
    Set<Long> purchasedStoreGoodsIds(Long accountId, List<Long> storeGoodsIdList);
}
