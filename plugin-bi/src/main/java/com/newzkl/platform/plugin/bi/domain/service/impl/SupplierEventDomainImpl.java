package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.GoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SettlementDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.TradeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.TrafficDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.UvDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.enums.SupplierGoodsBehaviorType;
import com.newzkl.platform.plugin.bi.model.enums.SupplierUvMetricType;
import com.newzkl.platform.plugin.bi.model.event.BiGoodsBehaviorEvent;
import com.newzkl.platform.plugin.bi.model.event.BiOrderDeliveryDoneEvent;
import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldEvent;
import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldItem;
import com.newzkl.platform.plugin.bi.model.event.BiRefundPassEvent;
import com.newzkl.platform.plugin.bi.model.event.BiSettleDoneEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 供应商工作台事件写入服务
 *
 * <p>一个事件 fan-out 多张宽表; 宽表行是增量 delta, 查询侧 SUM 还原。
 * 供应商归属、金额、商品与业务时间均由生产端携带, 本服务不反查业务域</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierEventDomainImpl implements SupplierEventDomain {

    private final BiEventWriteDomain eventWriteDomain;

    @Override
    public void onOrderPaySuccess(BiOrderGoodsSoldEvent event, String eventId) {
        if (event == null || StrUtil.isBlank(eventId) || event.getOrderId() == null) {
            log.warn("[BI][supplier] 支付成功事件缺少订单或事件ID, 跳过");
            return;
        }
        List<BiOrderGoodsSoldItem> items = event.getOrderItemList();
        if (CollUtil.isEmpty(items)) {
            log.warn("[BI][supplier] 支付成功事件无商品明细, 跳过: orderId={}", event.getOrderId());
            return;
        }
        LocalDateTime occurredAt = event.getOccurredAt();
        String statDate = businessDate(occurredAt);

        Map<Long, List<BiOrderGoodsSoldItem>> bySupplier = new LinkedHashMap<>();
        for (BiOrderGoodsSoldItem item : items) {
            if (item != null && item.getSupplierId() != null) {
                bySupplier.computeIfAbsent(item.getSupplierId(), k -> new java.util.ArrayList<>()).add(item);
            }
        }
        if (bySupplier.isEmpty()) {
            log.info("[BI][supplier] 支付成功事件无供应商归属, 不写供应商宽表: orderId={}", event.getOrderId());
            return;
        }

        for (Map.Entry<Long, List<BiOrderGoodsSoldItem>> entry : bySupplier.entrySet()) {
            Long supplierId = entry.getKey();
            List<BiOrderGoodsSoldItem> supplierItems = entry.getValue();
            Money payAmount = Money.ZERO;
            for (BiOrderGoodsSoldItem item : supplierItems) {
                payAmount = Money.add(payAmount, item.getSupplierAmount());
            }

            TradeDO trade = new TradeDO();
            trade.setSupplierOrderId(event.getOrderId());
            trade.setPayAmount(payAmount);
            trade.setPayOrderCount(1);
            trade.setStatDate(statDate);
            eventWriteDomain.write(trade, AccountEnum.Client.SUPPLIER, supplierId, event.getOrderId(),
                    BiEventType.SUPPLIER_TRADE_PAY, occurredAt, eventId + ":trade:" + supplierId);

            for (BiOrderGoodsSoldItem item : supplierItems) {
                writeSaleRow(supplierId, event, item, statDate, occurredAt, eventId);
            }

            if (event.getMemberId() == null) {
                log.warn("[BI][supplier] 支付成功事件缺少买家账号, 买家 UV 不写: orderId={}, supplierId={}",
                        event.getOrderId(), supplierId);
                continue;
            }
            UvDO uv = new UvDO();
            uv.setMetricType(SupplierUvMetricType.PAY_BUYER);
            uv.setObjectId(String.valueOf(event.getMemberId()));
            uv.setStatDate(statDate);
            eventWriteDomain.write(uv, AccountEnum.Client.SUPPLIER, supplierId, event.getOrderId(),
                    BiEventType.SUPPLIER_UV_PAY_BUYER, occurredAt,
                    eventId + ":uv:" + SupplierUvMetricType.PAY_BUYER.getCodeStr() + ":" + supplierId);
        }
    }

    @Override
    public void onOrderRefundSuccess(BiRefundPassEvent event, String eventId) {
        if (event == null || StrUtil.isBlank(eventId) || event.getSupplierId() == null) {
            log.warn("[BI][supplier] 退款成功事件缺少供应商或事件ID, 跳过");
            return;
        }
        LocalDateTime occurredAt = event.getOccurredAt();
        String statDate = businessDate(occurredAt);
        Long supplierId = event.getSupplierId();

        Money refundAmount = event.getSupplierAmount();
        if (refundAmount == null) {
            refundAmount = Money.ZERO;
            if (event.getItem() != null) {
                for (BiRefundPassEvent.BiRefundItem item : event.getItem()) {
                    refundAmount = Money.add(refundAmount, item.getSupplierAmount());
                }
            }
        }

        TradeDO trade = new TradeDO();
        trade.setSupplierOrderId(event.getOrderId());
        trade.setRefundAmount(refundAmount);
        trade.setStatDate(statDate);
        eventWriteDomain.write(trade, AccountEnum.Client.SUPPLIER, supplierId, event.getId(),
                BiEventType.SUPPLIER_TRADE_REFUND, occurredAt, eventId + ":trade:" + supplierId);

        if (event.getItem() == null) {
            return;
        }
        for (BiRefundPassEvent.BiRefundItem item : event.getItem()) {
            if (item == null || item.getSpuId() == null) {
                continue;
            }
            GoodsSalesDO goods = new GoodsSalesDO();
            goods.setSupplierOrderId(event.getOrderId());
            goods.setRefundItemId(item.getSkuOrderId());
            goods.setSpuId(item.getSpuId());
            goods.setSkuId(item.getSkuId());
            goods.setBrandId(item.getBrandId());
            goods.setRefundQty(item.getCount() == null ? BigDecimal.ZERO : BigDecimal.valueOf(item.getCount()));
            goods.setRefundAmount(item.getSupplierAmount());
            goods.setStatDate(statDate);
            eventWriteDomain.write(goods, AccountEnum.Client.SUPPLIER, supplierId, event.getId(),
                    BiEventType.SUPPLIER_GOODS_REFUND, occurredAt,
                    eventId + ":goods:" + supplierId + ":" + rowKey(item));
        }
    }

    @Override
    public void onOrderDelivered(BiOrderDeliveryDoneEvent event, String eventId) {
        if (event == null || StrUtil.isBlank(eventId) || event.getSupplierId() == null
                || event.getOrderId() == null) {
            log.warn("[BI][supplier] 发货完成事件缺少订单、供应商或事件ID, 跳过");
            return;
        }
        LocalDateTime occurredAt = event.getOccurredAt();
        TradeDO trade = new TradeDO();
        trade.setSupplierOrderId(event.getOrderId());
        trade.setSupplyOrderCount(1);
        trade.setStatDate(businessDate(occurredAt));
        eventWriteDomain.write(trade, AccountEnum.Client.SUPPLIER, event.getSupplierId(), event.getOrderId(),
                BiEventType.SUPPLIER_TRADE_DELIVER, occurredAt, eventId + ":trade:" + event.getSupplierId());
    }

    @Override
    public void onSettlement(BiSettleDoneEvent event, String eventId) {
        if (event == null || StrUtil.isBlank(eventId) || event.getSupplierId() == null) {
            log.warn("[BI][supplier] 结算事件缺少供应商或事件ID, 跳过");
            return;
        }
        Money settleAmount = event.getSettleAmount() == null ? Money.ZERO : event.getSettleAmount();
        Money depositAmount = event.getDepositAmount() == null ? Money.ZERO : event.getDepositAmount();
        SettlementDO row = new SettlementDO();
        row.setSettleAmount(settleAmount.subtract(depositAmount));
        row.setStatDate(businessDate(event.getOccurredAt()));
        eventWriteDomain.write(row, AccountEnum.Client.SUPPLIER, event.getSupplierId(),
                event.getSettleRecordId(), BiEventType.SUPPLIER_SETTLEMENT, event.getOccurredAt(), eventId);
    }

    @Override
    public void onGoodsBehavior(BiGoodsBehaviorEvent event, String eventId) {
        if (event == null || StrUtil.isBlank(eventId) || event.getSupplierId() == null) {
            log.warn("[BI][supplier] 商品行为事件缺少供应商或事件ID, 跳过");
            return;
        }
        SupplierGoodsBehaviorType behaviorType = SupplierGoodsBehaviorType.getByCode(event.getBehaviorType());
        if (behaviorType == null) {
            log.warn("[BI][supplier] 未知商品行为类型, 跳过: behaviorType={}", event.getBehaviorType());
            return;
        }
        boolean visit = SupplierGoodsBehaviorType.VISIT == behaviorType;
        LocalDateTime occurredAt = event.getOccurredAt();
        String statDate = businessDate(occurredAt);
        Long supplierId = event.getSupplierId();

        TrafficDO traffic = new TrafficDO();
        traffic.setSpuId(event.getSpuId());
        traffic.setSkuId(event.getSkuId());
        traffic.setBehaviorType(behaviorType);
        traffic.setStatDate(statDate);
        eventWriteDomain.write(traffic, AccountEnum.Client.SUPPLIER, supplierId, event.getSpuId(),
                visit ? BiEventType.SUPPLIER_GOODS_VISIT : BiEventType.SUPPLIER_GOODS_CLICK,
                occurredAt, eventId + ":traffic");

        if (StrUtil.isBlank(event.getVisitorId())) {
            log.warn("[BI][supplier] 商品行为事件缺少访客标识, UV 不写: supplierId={}, spuId={}, behaviorType={}",
                    supplierId, event.getSpuId(), event.getBehaviorType());
            return;
        }
        UvDO uv = new UvDO();
        uv.setMetricType(behaviorType.getMetricType());
        uv.setObjectId(event.getVisitorId());
        uv.setStatDate(statDate);
        eventWriteDomain.write(uv, AccountEnum.Client.SUPPLIER, supplierId, event.getSpuId(),
                visit ? BiEventType.SUPPLIER_UV_VISIT : BiEventType.SUPPLIER_UV_CLICK,
                occurredAt, eventId + ":uv:" + behaviorType.getMetricType().getCodeStr());
    }

    private void writeSaleRow(Long supplierId, BiOrderGoodsSoldEvent event, BiOrderGoodsSoldItem item,
                              String statDate, LocalDateTime occurredAt, String eventId) {
        if (item.getSpuId() == null) {
            log.warn("[BI][supplier] 支付明细缺少 SPU, 跳过商品销售行: orderId={}, skuOrderId={}",
                    event.getOrderId(), item.getSkuOrderId());
            return;
        }
        GoodsSalesDO goods = new GoodsSalesDO();
        goods.setSupplierOrderId(event.getOrderId());
        goods.setOrderItemId(item.getSkuOrderId());
        goods.setSpuId(item.getSpuId());
        goods.setSkuId(item.getSkuId());
        goods.setBrandId(item.getBrandId());
        goods.setSaleQty(item.getCount() == null ? BigDecimal.ZERO : BigDecimal.valueOf(item.getCount()));
        goods.setSaleAmount(item.getSupplierAmount());
        goods.setStatDate(statDate);
        eventWriteDomain.write(goods, AccountEnum.Client.SUPPLIER, supplierId, event.getOrderId(),
                BiEventType.SUPPLIER_GOODS_SALE, occurredAt,
                eventId + ":goods:" + supplierId + ":" + rowKey(item));
    }

    private String rowKey(BiOrderGoodsSoldItem item) {
        return item.getSkuOrderId() != null ? String.valueOf(item.getSkuOrderId())
                : (item.getSkuId() != null ? "sku:" + item.getSkuId() : "spu:" + item.getSpuId());
    }

    private String rowKey(BiRefundPassEvent.BiRefundItem item) {
        return item.getSkuOrderId() != null ? String.valueOf(item.getSkuOrderId())
                : (item.getSkuId() != null ? "sku:" + item.getSkuId() : "spu:" + item.getSpuId());
    }

    private String businessDate(LocalDateTime occurredAt) {
        LocalDateTime time = occurredAt != null ? occurredAt : LocalDateTime.now();
        return time.toLocalDate().toString();
    }
}
