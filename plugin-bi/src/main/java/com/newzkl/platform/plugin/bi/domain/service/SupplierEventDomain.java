package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.base.common.core.model.money.Money;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 供应商侧(supplier)BI 事件领域服务
 *
 * <p>维护 supplier HOME 三类增量: ①「在架供货SKU」消费 SKU 进出"在架集合"的事件
 * (SPU 上下架、审核通过直接上架、在架期间的 SKU 增删); ②「本月供货订单」消费供货订单支付成功事件;
 * ③「本月结算金额」消费结算完成事件
 * 生产端已完成状态判定、归属去重与金额单位处理并随事件带账号, 故本服务不判状态、不反查业务域,
 * 只做增量累加与落库</p>
 *
 * <p>各方法末尾的 {@code eventId} 是数据库级幂等键(取生产端本地消息 id): 缺失则告警跳过,
 * 重复则由宽表 {@code uk_event_id} 挡住 —— 两层都在 {@code BiEventWriteDomain} 一处实现</p>
 */
public interface SupplierEventDomain {

    /**
     * SKU 进入在架集合: 在架供货SKU + SKU 个数
     *
     * @param accountId  归属供应商账号(由生产方携带)
     * @param spuId      SPU 主键
     * @param skuIdList  进入在架集合的 SKU 主键集合
     * @param occurredAt 业务真实发生时间, 为 null 时退化为消费时间并告警
     * @param eventId    事件ID(数据库级幂等键)
     */
    void onSkuAdd(Long accountId, Long spuId, List<Long> skuIdList, LocalDateTime occurredAt, String eventId);

    /**
     * SKU 移出在架集合: 在架供货SKU - SKU 个数
     *
     * @param accountId  归属供应商账号(由生产方携带)
     * @param spuId      SPU 主键
     * @param skuIdList  移出在架集合的 SKU 主键集合
     * @param occurredAt 业务真实发生时间, 为 null 时退化为消费时间并告警
     * @param eventId    事件ID(数据库级幂等键)
     */
    void onSkuDelete(Long accountId, Long spuId, List<Long> skuIdList, LocalDateTime occurredAt, String eventId);

    /**
     * 供货订单支付成功: 本月供货订单 +1
     *
     * <p>调用方需保证同一"订单 × 供应商"只调用一次(订单商品售出事件按供应商去重后派生);
     * 幂等键须带供应商后缀, 避免同单多供应商共用一个事件ID</p>
     *
     * @param supplierId 归属供应商账号(由生产方携带)
     * @param orderId    订单主键
     * @param occurredAt 业务真实发生时间(支付成功时刻), 为 null 时退化为消费时间并告警
     * @param eventId    事件ID(数据库级幂等键)
     */
    void onSupplyOrderPaid(Long supplierId, Long orderId, LocalDateTime occurredAt, String eventId);

    /**
     * 供货商品退款: 商品销售宽表销量/销售额 -
     *
     * <p>生产端只在**退款通过**(售后成立)时投递; 件数与供货额仍为正数, 负号由消费侧施加。
     * 通用商品销售宽表暂只接正向成交, 退款仍落在供应商商品销售宽表</p>
     *
     * @param supplierId 归属供应商账号(由生产方携带)
     * @param spuId      商品(SPU)主键
     * @param refundId   售后单主键(事实单据主键, 用于明细追溯), 早期消息缺失时为 null
     * @param count       件数(正数)
     * @param salesAmount 供货额(正数, 负号由消费侧施加)
     * @param occurredAt  业务真实发生时间(退款通过时刻), 为 null 时退化为消费时间并告警
     * @param eventId     事件ID(数据库级幂等键)
     */
    void onGoodsSoldRefund(Long supplierId, Long spuId, Long refundId, Integer count, Money salesAmount,
                           LocalDateTime occurredAt, String eventId);

    /**
     * 结算完成: 本月结算金额 + 结算金额
     *
     * <p>消费侧按结算金额累加本月结算额与结算趋势</p>
     *
     * @param supplierId     归属供应商账号(由生产方携带)
     * @param settleRecordId 结算单主键
     * @param settleAmount   结算金额
     * @param occurredAt     业务真实发生时间(结算单生成时刻), 为 null 时退化为消费时间并告警
     * @param eventId        事件ID(数据库级幂等键)
     */
    void onSettleDone(Long supplierId, Long settleRecordId, Money settleAmount, LocalDateTime occurredAt,
                      String eventId);
}
