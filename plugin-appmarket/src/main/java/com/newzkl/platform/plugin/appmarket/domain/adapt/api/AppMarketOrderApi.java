package com.newzkl.platform.plugin.appmarket.domain.adapt.api;

import java.util.List;

/**
 * 订单域出站端口
 *
 * <p>结算完成事件为供应商月度聚合维度, 经此按结算单反查归属订单</p>
 *
 * @author noah
 */
public interface AppMarketOrderApi {

    /**
     * 按结算单主键反查订单主键集
     *
     * @param settleRecordId 结算单主键
     * @return 订单主键集, 无归属订单返回空列表
     */
    List<Long> orderIdsBySettleRecord(Long settleRecordId);
}
