package com.newzkl.platform.plugin.bi.domain.service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 供应商侧(supplier)BI 事件领域服务
 *
 * <p>维护 supplier HOME 四类增量: ①「在架供货SKU」消费 SKU 进出"在架集合"的事件
 * (SPU 上下架、审核通过直接上架、在架期间的 SKU 增删); ②「待审核」消费 SPU 提交审核与
 * 审核完成(通过/拒绝/终止)事件; ③「本月供货订单」消费供货订单支付成功事件;
 * ④「本月结算金额」消费结算完成事件。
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
     * SPU 提交审核: 待审核 +1
     *
     * @param accountId  归属供应商账号(由生产方携带)
     * @param spuId      SPU 主键
     * @param occurredAt 业务真实发生时间, 为 null 时退化为消费时间并告警
     * @param eventId    事件ID(数据库级幂等键)
     */
    void onSpuAuditSubmit(Long accountId, Long spuId, LocalDateTime occurredAt, String eventId);

    /**
     * SPU 审核完成(通过/拒绝/终止): 待审核 -1
     *
     * @param accountId  归属供应商账号(由生产方携带)
     * @param spuId      SPU 主键
     * @param occurredAt 业务真实发生时间, 为 null 时退化为消费时间并告警
     * @param eventId    事件ID(数据库级幂等键)
     */
    void onSpuAuditFinished(Long accountId, Long spuId, LocalDateTime occurredAt, String eventId);

    /**
     * 供货订单支付成功: 本月供货订单 +1, 同时待办「等待发货」+1
     *
     * <p>生产端已按"订单 × 供应商"去重——同一订单含该供应商多件商品只投递一次</p>
     *
     * @param supplierId 归属供应商账号(由生产方携带)
     * @param orderId    订单主键
     * @param occurredAt 业务真实发生时间(支付成功时刻), 为 null 时退化为消费时间并告警
     * @param eventId    事件ID(数据库级幂等键)
     */
    void onSupplyOrderPaid(Long supplierId, Long orderId, LocalDateTime occurredAt, String eventId);

    /**
     * 供货发货完成: 待办「等待发货」-1
     *
     * <p>生产端已按"该订单该供应商是否还有待发货 SKU 行"投影(平台发货完成 / 未发货行被退款关闭),
     * 同一"订单 × 供应商"只投一条, 故消费侧只做 -1</p>
     *
     * @param supplierId 归属供应商账号(由生产方携带)
     * @param orderId    订单主键
     * @param occurredAt 业务真实发生时间(发货完成时刻 / 退款通过时刻), 为 null 时退化为消费时间并告警
     * @param eventId    事件ID(数据库级幂等键)
     */
    void onSupplyOrderDelivered(Long supplierId, Long orderId, LocalDateTime occurredAt, String eventId);

    /**
     * 发起售后申请: 待办「售后单数量」+1
     *
     * <p>买家/渠道商提交售后单即 +1(进行中口径, 含待审核/待退货/退款中); 一单一消息, 消费侧只做 +1</p>
     *
     * @param supplierId 归属供应商账号(由生产方携带)
     * @param refundId   售后单主键
     * @param occurredAt 业务真实发生时间(售后申请时刻), 为 null 时退化为消费时间并告警
     * @param eventId    事件ID(数据库级幂等键)
     */
    void onRefundApply(Long supplierId, Long refundId, LocalDateTime occurredAt, String eventId);

    /**
     * 售后结束: 待办「售后单数量」-1
     *
     * <p>生产端只在售后单进入**终态**(已完成/已拒绝/已关闭)时投递, 中间态不投 → 消费侧只做 -1</p>
     *
     * @param supplierId 归属供应商账号(由生产方携带)
     * @param refundId   售后单主键
     * @param occurredAt 业务真实发生时间(进入终态时刻), 为 null 时退化为消费时间并告警
     * @param eventId    事件ID(数据库级幂等键)
     */
    void onRefundFinish(Long supplierId, Long refundId, LocalDateTime occurredAt, String eventId);

    /**
     * SPU 变更工单提交: 待办「待审核工单」+1
     *
     * <p>商品变更走工单审批(plugin-audit 的 {@code spu_work_table}), 逐 SPU 一工单;
     * 提交即 +1, 消费侧只做 +1</p>
     *
     * @param accountId   归属供应商账号(工单申请人, 由生产方携带)
     * @param workTableId 工单主键
     * @param occurredAt  业务真实发生时间(提交时刻), 为 null 时退化为消费时间并告警
     * @param eventId     事件ID(数据库级幂等键)
     */
    void onWorkTableSubmit(Long accountId, Long workTableId, LocalDateTime occurredAt, String eventId);

    /**
     * SPU 变更工单审核终结(通过/未通过/终止): 待办「待审核工单」-1
     *
     * <p>生产端只在三个终态投递(同一 tag), 消费侧只做 -1</p>
     *
     * @param accountId   归属供应商账号(工单申请人, 由生产方携带)
     * @param workTableId 工单主键
     * @param occurredAt  业务真实发生时间(审核终结时刻), 为 null 时退化为消费时间并告警
     * @param eventId     事件ID(数据库级幂等键)
     */
    void onWorkTableFinish(Long accountId, Long workTableId, LocalDateTime occurredAt, String eventId);

    /**
     * 供货商品售出: 商品销售宽表销量/销售额 +
     *
     * <p>订单全部支付成功后由生产端按"供应商 × SPU"投影（同一 SPU 的多个 SKU 行已聚合件数与供货额），
     * 故消费侧只按 {@code count}/{@code salesCent} 累加，不判状态、不反查商品域</p>
     *
     * @param supplierId 归属供应商账号(由生产方携带)
     * @param spuId      商品(SPU)主键
     * @param orderId    订单主键(事实单据主键, 用于明细追溯), 早期消息缺失时为 null
     * @param count      件数(正数)
     * @param salesCent  供货额(分, 正数; 消费侧换算为元)
     * @param occurredAt 业务真实发生时间(支付成功时刻), 为 null 时退化为消费时间并告警
     * @param eventId    事件ID(数据库级幂等键)
     */
    void onGoodsSold(Long supplierId, Long spuId, Long orderId, Integer count, Long salesCent,
                     LocalDateTime occurredAt, String eventId);

    /**
     * 供货商品退款: 商品销售宽表销量/销售额 -
     *
     * <p>生产端只在**退款通过**(售后成立)时投递; 件数与供货额仍为正数, 负号由消费侧施加</p>
     *
     * @param supplierId 归属供应商账号(由生产方携带)
     * @param spuId      商品(SPU)主键
     * @param refundId   售后单主键(事实单据主键, 用于明细追溯), 早期消息缺失时为 null
     * @param count      件数(正数)
     * @param salesCent  供货额(分, 正数)
     * @param occurredAt 业务真实发生时间(退款通过时刻), 为 null 时退化为消费时间并告警
     * @param eventId    事件ID(数据库级幂等键)
     */
    void onGoodsSoldRefund(Long supplierId, Long spuId, Long refundId, Integer count, Long salesCent,
                           LocalDateTime occurredAt, String eventId);

    /**
     * 结算完成: 本月结算金额 + 结算金额
     *
     * <p>金额单位为分(与 Money 原生单位一致), 消费侧换算为元后累加</p>
     *
     * @param supplierId     归属供应商账号(由生产方携带)
     * @param settleRecordId 结算单主键
     * @param settleCent     结算金额(分)
     * @param occurredAt     业务真实发生时间(结算单生成时刻), 为 null 时退化为消费时间并告警
     * @param eventId        事件ID(数据库级幂等键)
     */
    void onSettleDone(Long supplierId, Long settleRecordId, Long settleCent, LocalDateTime occurredAt,
                      String eventId);
}
