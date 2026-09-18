package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierGoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierHomeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierSettleTrendDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierTodoDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 供应商侧(supplier)BI 事件写入服务
 *
 * <p>归属账号与 SKU 个数都由生产方随事件带来(负载已含 accountId 与 skuIdList),
 * 本服务不注入商品域、不反查业务数据, 只按带符号增量落库</p>
 *
 * <p>宽表行 = 增量 delta 不是快照, 查询侧 {@code SupplierStatDomainImpl.home} 对
 * {@code on_shelf_sku_count} 做 SUM 还原当前值；增量为 0 或缺失归属账号时不落库。
 * 公共字段填充与业务日路由由 {@link BiEventWriteDomain} 统一承担</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierEventDomainImpl implements SupplierEventDomain {

    /** 趋势月份键格式: 跨年不合并, 且字符串序 = 时间序(查询侧可直接排序) */
    private static final DateTimeFormatter MONTH_KEY_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    private final BiEventWriteDomain eventWriteDomain;

    @Override
    public void onSkuAdd(Long accountId, Long spuId, List<Long> skuIdList, LocalDateTime occurredAt,
                         String eventId) {
        writeSkuChange(accountId, spuId, CollUtil.size(skuIdList), BiEventType.SUPPLIER_SKU_ADD, occurredAt, eventId);
    }

    @Override
    public void onSkuDelete(Long accountId, Long spuId, List<Long> skuIdList, LocalDateTime occurredAt,
                            String eventId) {
        writeSkuChange(accountId, spuId, -CollUtil.size(skuIdList), BiEventType.SUPPLIER_SKU_DELETE, occurredAt,
                eventId);
    }

    @Override
    public void onSpuAuditSubmit(Long accountId, Long spuId, LocalDateTime occurredAt, String eventId) {
        writePendingAuditChange(accountId, spuId, 1, BiEventType.SUPPLIER_SPU_AUDIT_SUBMIT, occurredAt, eventId);
    }

    @Override
    public void onSpuAuditFinished(Long accountId, Long spuId, LocalDateTime occurredAt, String eventId) {
        writePendingAuditChange(accountId, spuId, -1, BiEventType.SUPPLIER_SPU_AUDIT_FINISH, occurredAt, eventId);
    }

    @Override
    public void onSupplyOrderPaid(Long supplierId, Long orderId, LocalDateTime occurredAt, String eventId) {
        if (supplierId == null || orderId == null) {
            log.warn("[BI][supplier] 供货订单事件缺少归属账号, 跳过: supplierId={}, orderId={}", supplierId, orderId);
            return;
        }
        SupplierHomeDO entity = new SupplierHomeDO();
        entity.setMonthSupplyOrderCount(1);
        eventWriteDomain.write(entity, AccountEnum.Client.SUPPLIER, supplierId, orderId,
                BiEventType.SUPPLIER_SUPPLY_ORDER_PAID, occurredAt, eventId);

        // 同一事件的第二张宽表: 待办「等待发货」+1(粒度同为订单 × 供应商, 生产端已去重)
        SupplierTodoDO todo = new SupplierTodoDO();
        todo.setWaitDeliveryCount(1);
        eventWriteDomain.write(todo, AccountEnum.Client.SUPPLIER, supplierId, orderId,
                BiEventType.SUPPLIER_SUPPLY_ORDER_PAID, occurredAt, eventId);
        log.info("[BI][supplier] 本月供货订单 +1 / 等待发货 +1: supplierId={}, orderId={}", supplierId, orderId);
    }

    @Override
    public void onSupplyOrderDelivered(Long supplierId, Long orderId, LocalDateTime occurredAt, String eventId) {
        if (supplierId == null || orderId == null) {
            log.warn("[BI][supplier] 供货发货事件缺少归属账号, 跳过: supplierId={}, orderId={}", supplierId, orderId);
            return;
        }
        SupplierTodoDO todo = new SupplierTodoDO();
        todo.setWaitDeliveryCount(-1);
        eventWriteDomain.write(todo, AccountEnum.Client.SUPPLIER, supplierId, orderId,
                BiEventType.SUPPLIER_SUPPLY_ORDER_DELIVERED, occurredAt, eventId);
        log.info("[BI][supplier] 等待发货 -1: supplierId={}, orderId={}", supplierId, orderId);
    }

    @Override
    public void onRefundApply(Long supplierId, Long refundId, LocalDateTime occurredAt, String eventId) {
        if (supplierId == null || refundId == null) {
            log.warn("[BI][supplier] 售后申请事件缺少归属账号, 跳过: supplierId={}, refundId={}", supplierId, refundId);
            return;
        }
        SupplierTodoDO todo = new SupplierTodoDO();
        todo.setAfterSaleCount(1);
        eventWriteDomain.write(todo, AccountEnum.Client.SUPPLIER, supplierId, refundId,
                BiEventType.SUPPLIER_REFUND_APPLY, occurredAt, eventId);
        log.info("[BI][supplier] 售后单数量 +1: supplierId={}, refundId={}", supplierId, refundId);
    }

    @Override
    public void onRefundFinish(Long supplierId, Long refundId, LocalDateTime occurredAt, String eventId) {
        if (supplierId == null || refundId == null) {
            log.warn("[BI][supplier] 售后结束事件缺少归属账号, 跳过: supplierId={}, refundId={}", supplierId, refundId);
            return;
        }
        SupplierTodoDO todo = new SupplierTodoDO();
        todo.setAfterSaleCount(-1);
        eventWriteDomain.write(todo, AccountEnum.Client.SUPPLIER, supplierId, refundId,
                BiEventType.SUPPLIER_REFUND_FINISH, occurredAt, eventId);
        log.info("[BI][supplier] 售后单数量 -1: supplierId={}, refundId={}", supplierId, refundId);
    }

    @Override
    public void onWorkTableSubmit(Long accountId, Long workTableId, LocalDateTime occurredAt, String eventId) {
        if (accountId == null || workTableId == null) {
            log.warn("[BI][supplier] 工单提交事件缺少归属账号, 跳过: accountId={}, workTableId={}", accountId, workTableId);
            return;
        }
        SupplierTodoDO todo = new SupplierTodoDO();
        todo.setPendingWorkOrderCount(1);
        eventWriteDomain.write(todo, AccountEnum.Client.SUPPLIER, accountId, workTableId,
                BiEventType.SUPPLIER_WORKTABLE_SUBMIT, occurredAt, eventId);
        log.info("[BI][supplier] 待审核工单 +1: supplierId={}, workTableId={}", accountId, workTableId);
    }

    @Override
    public void onWorkTableFinish(Long accountId, Long workTableId, LocalDateTime occurredAt, String eventId) {
        if (accountId == null || workTableId == null) {
            log.warn("[BI][supplier] 工单终结事件缺少归属账号, 跳过: accountId={}, workTableId={}", accountId, workTableId);
            return;
        }
        SupplierTodoDO todo = new SupplierTodoDO();
        todo.setPendingWorkOrderCount(-1);
        eventWriteDomain.write(todo, AccountEnum.Client.SUPPLIER, accountId, workTableId,
                BiEventType.SUPPLIER_WORKTABLE_FINISH, occurredAt, eventId);
        log.info("[BI][supplier] 待审核工单 -1: supplierId={}, workTableId={}", accountId, workTableId);
    }

    @Override
    public void onGoodsSold(Long supplierId, Long spuId, Long orderId, Integer count, Long salesCent,
                            LocalDateTime occurredAt, String eventId) {
        writeGoodsSales(supplierId, spuId, orderId, count, salesCent, 1,
                BiEventType.SUPPLIER_GOODS_SOLD, occurredAt, eventId);
    }

    @Override
    public void onGoodsSoldRefund(Long supplierId, Long spuId, Long refundId, Integer count, Long salesCent,
                                  LocalDateTime occurredAt, String eventId) {
        writeGoodsSales(supplierId, spuId, refundId, count, salesCent, -1,
                BiEventType.SUPPLIER_GOODS_SOLD_REFUND, occurredAt, eventId);
    }

    /**
     * 商品销售宽表增量写入: 销量/供货额按方向累加(退款为负)
     *
     * <p>事件金额单位为分, 宽表字段为元 → {@code movePointLeft(2)} 无损换算(与结算侧同口径);
     * 件数与金额都为 0 时不落库(skill 铁律 5)</p>
     *
     * @param factId 事实单据主键(售出=订单主键, 退款=售后单主键), 早期消息缺失时为 null
     * @param sign   1 = 售出, -1 = 退款
     */
    private void writeGoodsSales(Long supplierId, Long spuId, Long factId, Integer count, Long salesCent, int sign,
                                 BiEventType eventType, LocalDateTime occurredAt, String eventId) {
        if (supplierId == null || spuId == null) {
            log.warn("[BI][supplier] 商品销售事件缺少归属账号或商品, 跳过: supplierId={}, spuId={}", supplierId, spuId);
            return;
        }
        int countDelta = (count == null ? 0 : count) * sign;
        BigDecimal amountDelta = salesCent == null ? null
                : BigDecimal.valueOf(salesCent).movePointLeft(2).multiply(BigDecimal.valueOf(sign));
        if (countDelta == 0 && (amountDelta == null || amountDelta.signum() == 0)) {
            log.info("[BI][supplier] 商品销售增量为 0, 不落库: supplierId={}, spuId={}", supplierId, spuId);
            return;
        }
        SupplierGoodsSalesDO entity = new SupplierGoodsSalesDO();
        entity.setSpuId(spuId);
        entity.setSalesCount(countDelta);
        entity.setSalesAmount(amountDelta);
        eventWriteDomain.write(entity, AccountEnum.Client.SUPPLIER, supplierId, factId, eventType, occurredAt, eventId);
        log.info("[BI][supplier] 商品销售变更: factId={}, supplierId={}, spuId={}, countDelta={}, amountDelta={}元",
                factId, supplierId, spuId, countDelta, amountDelta);
    }

    @Override
    public void onSettleDone(Long supplierId, Long settleRecordId, Long settleCent, LocalDateTime occurredAt,
                             String eventId) {
        if (supplierId == null || settleCent == null) {
            log.warn("[BI][supplier] 结算事件缺少归属账号或金额, 跳过: supplierId={}, settleRecordId={}, settleCent={}",
                    supplierId, settleRecordId, settleCent);
            return;
        }
        if (settleCent == 0L) {
            log.info("[BI][supplier] 结算金额为 0, 不落库: supplierId={}, settleRecordId={}", supplierId, settleRecordId);
            return;
        }
        SupplierHomeDO entity = new SupplierHomeDO();
        // 事件金额单位为分, 宽表字段为元: movePointLeft(2) 为无损换算(不丢分位)
        entity.setMonthSettleAmount(BigDecimal.valueOf(settleCent).movePointLeft(2));
        eventWriteDomain.write(entity, AccountEnum.Client.SUPPLIER, supplierId, settleRecordId,
                BiEventType.SUPPLIER_SETTLE_DONE, occurredAt, eventId);

        // 供货结算趋势(按结算月, 万元): 同一事件再写一行趋势记录, 供按月曲线聚合
        SupplierSettleTrendDO trend = new SupplierSettleTrendDO();
        trend.setMonth(settleMonth(occurredAt));
        trend.setAmount(BigDecimal.valueOf(settleCent).movePointLeft(6));
        eventWriteDomain.write(trend, AccountEnum.Client.SUPPLIER, supplierId, settleRecordId,
                BiEventType.SUPPLIER_SETTLE_DONE, occurredAt, eventId);

        log.info("[BI][supplier] 本月结算金额累加: supplierId={}, settleRecordId={}, settleCent={}, "
                        + "settleYuan={}, settleMonth={}",
                supplierId, settleRecordId, settleCent, entity.getMonthSettleAmount(), trend.getMonth());
    }

    // ==================== 私有 ====================

    /**
     * SKU 进出在架集合的写入: 按带符号增量落库
     *
     * <p>生产端保证事件只在该 SPU 在架时投递(上下架整体进出、在架期间的 SKU 增删), 且已带上归属账号,
     * 故这里既不判状态也不反查商品域</p>
     *
     * @param delta 带符号增量, 新增为正删除为负, 为 0 不落库
     */
    private void writeSkuChange(Long accountId, Long spuId, int delta, BiEventType eventType,
                                LocalDateTime occurredAt, String eventId) {
        if (delta == 0) {
            log.info("[BI][supplier] SKU 事件增量为 0, 不落库: accountId={}, spuId={}", accountId, spuId);
            return;
        }
        if (accountId == null || spuId == null) {
            log.warn("[BI][supplier] SKU 事件缺少归属账号, 跳过: accountId={}, spuId={}, eventType={}",
                    accountId, spuId, eventType);
            return;
        }
        SupplierHomeDO entity = new SupplierHomeDO();
        entity.setOnShelfSkuCount(delta);
        eventWriteDomain.write(entity, AccountEnum.Client.SUPPLIER, accountId, spuId, eventType, occurredAt, eventId);
        log.info("[BI][supplier] 在架供货SKU 变更: supplierId={}, spuId={}, eventType={}, delta={}",
                accountId, spuId, eventType, delta);
    }

    /**
     * 结算月键(如 "2026-03")
     *
     * <p>用 {@code yyyy-MM} 而非中文"3月": 跨年同月不会合并成一行; 与写入层的 occurredAt 缺失
     * 退化保持一致 —— 未携带业务时间时取当前时间</p>
     */
    private String settleMonth(LocalDateTime occurredAt) {
        LocalDateTime time = occurredAt != null ? occurredAt : LocalDateTime.now();
        return time.format(MONTH_KEY_FORMATTER);
    }

    /**
     * 待审核数量的增量落库
     *
     * <p>提交审核 +1、审核完成(通过/拒绝/终止) -1; 动作判定与归属账号均由生产方完成</p>
     *
     * @param delta 带符号增量: 提交 +1, 审核完成 -1
     */
    private void writePendingAuditChange(Long accountId, Long spuId, int delta, BiEventType eventType,
                                         LocalDateTime occurredAt, String eventId) {
        if (accountId == null || spuId == null) {
            log.warn("[BI][supplier] 审核事件缺少归属账号, 跳过: accountId={}, spuId={}, eventType={}",
                    accountId, spuId, eventType);
            return;
        }
        SupplierHomeDO entity = new SupplierHomeDO();
        entity.setPendingAuditCount(delta);
        eventWriteDomain.write(entity, AccountEnum.Client.SUPPLIER, accountId, spuId, eventType, occurredAt, eventId);
        log.info("[BI][supplier] 待审核变更: supplierId={}, spuId={}, eventType={}, delta={}",
                accountId, spuId, eventType, delta);
    }
}
