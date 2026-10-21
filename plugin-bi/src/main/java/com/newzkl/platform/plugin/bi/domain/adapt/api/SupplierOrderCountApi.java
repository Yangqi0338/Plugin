package com.newzkl.platform.plugin.bi.domain.adapt.api;

/**
 * 供应商订单/售后计数出站端口
 *
 * <p>按供应商账号对订单/售后业务事实表计数: 消费侧只见本端口, 由基础设施层经 Base 订单域仓储实现</p>
 */
public interface SupplierOrderCountApi {

    /**
     * 供应商待发货订单数
     *
     * @param supplierId 非空供应商账号
     * @return 订单状态为待发货(WAIT_DELIVERY)的存量订单数
     */
    int countWaitDelivery(Long supplierId);

    /**
     * 供应商售后中单数
     *
     * @param supplierId 非空供应商账号
     * @return 售后状态非终态(进行中)的存量售后单数
     */
    int countAfterSale(Long supplierId);
}
