package com.newzkl.platform.plugin.bi.domain.service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 供应商侧(supplier)BI 事件领域服务
 *
 * <p>维护 supplier HOME 两类增量: ①「在架供货SKU」消费 SKU 进出"在架集合"的事件
 * (SPU 上下架、审核通过直接上架、在架期间的 SKU 增删); ②「待审核」消费 SPU 提交审核与
 * 审核完成(通过/拒绝/终止)事件。
 * 生产端已完成状态判定并随事件带归属账号, 故本服务不判状态、不反查商品域, 只做增量累加与落库</p>
 */
public interface SupplierEventDomain {

    /**
     * SKU 进入在架集合: 在架供货SKU + SKU 个数
     *
     * @param accountId  归属供应商账号(由生产方携带)
     * @param spuId      SPU 主键
     * @param skuIdList  进入在架集合的 SKU 主键集合
     * @param occurredAt 业务真实发生时间, 为 null 时退化为消费时间并告警
     */
    void onSkuAdd(Long accountId, Long spuId, List<Long> skuIdList, LocalDateTime occurredAt);

    /**
     * SKU 移出在架集合: 在架供货SKU - SKU 个数
     *
     * @param accountId  归属供应商账号(由生产方携带)
     * @param spuId      SPU 主键
     * @param skuIdList  移出在架集合的 SKU 主键集合
     * @param occurredAt 业务真实发生时间, 为 null 时退化为消费时间并告警
     */
    void onSkuDelete(Long accountId, Long spuId, List<Long> skuIdList, LocalDateTime occurredAt);

    /**
     * SPU 提交审核: 待审核 +1
     *
     * @param accountId  归属供应商账号(由生产方携带)
     * @param spuId      SPU 主键
     * @param occurredAt 业务真实发生时间, 为 null 时退化为消费时间并告警
     */
    void onSpuAuditSubmit(Long accountId, Long spuId, LocalDateTime occurredAt);

    /**
     * SPU 审核完成(通过/拒绝/终止): 待审核 -1
     *
     * @param accountId  归属供应商账号(由生产方携带)
     * @param spuId      SPU 主键
     * @param occurredAt 业务真实发生时间, 为 null 时退化为消费时间并告警
     */
    void onSpuAuditFinished(Long accountId, Long spuId, LocalDateTime occurredAt);
}
