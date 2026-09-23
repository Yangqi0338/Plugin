package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldEvent;

/**
 * 商品销售事件领域服务(三端共用的通用宽表写入)
 *
 * <p>消费订单支付成功的整单事件: 逐 SKU 行落商品销售宽表(供应商维/渠道维/商品维一次写全),
 * 并按行携带的市场快照 fan-out 落市场销售宽表; 另按负载里的供应商去重派生该供应商的"本月供货订单 +1"。
 * 归属维度全部随负载下发, 本服务不反查业务域</p>
 */
public interface GoodsSalesEventDomain {

    /**
     * 订单商品售出: 逐 SKU 行销量/货款额/C 端付款额 +, 按归属市场 fan-out, 并按供应商去重派生供货订单 +1
     *
     * <p>一事件多行落库, 每行的事件ID由"事件ID + 明细键(+市场键)"复合而成, 以适配宽表单表的唯一键约束</p>
     *
     * @param event   整单售出事件(订单头 + 全部 SKU 行, 行内含归属市场快照)
     * @param eventId 事件ID(数据库级幂等键, 取生产端本地消息 id)
     */
    void onOrderGoodsSold(BiOrderGoodsSoldEvent event, String eventId);
}