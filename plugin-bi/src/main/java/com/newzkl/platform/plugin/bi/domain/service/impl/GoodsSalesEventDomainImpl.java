package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.domain.service.GoodsSalesEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.GoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.MarketGoodsSalesDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldEvent;
import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 商品销售事件领域服务实现
 *
 * <p>归属维度(供应商/渠道商/市场)与商品维度都取自事件负载, 本服务不注入业务域服务、不反查业务数据。
 * 一事件多行落库, 每行事件ID复合"事件ID + 明细键(+ 市场键)"(宽表每表 {@code uk_event_id} 唯一,
 * 共用一个事件ID会让第 2 行起被幂等吞掉)</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GoodsSalesEventDomainImpl implements GoodsSalesEventDomain {

    /** 供货订单行的事件ID后缀: 同一订单按供应商去重后各占一行 */
    private static final String SUPPLIER_EVENT_ID_SUFFIX = ":supplier:";

    /** 市场行的事件ID后缀: 同一明细行按归属市场各占一行 */
    private static final String MARKET_EVENT_ID_SUFFIX = ":market:";

    private final BiEventWriteDomain eventWriteDomain;
    private final SupplierEventDomain supplierEventDomain;

    @Override
    public void onOrderGoodsSold(BiOrderGoodsSoldEvent event, String eventId) {
        if (event == null || StrUtil.isBlank(eventId)) {
            log.warn("[BI][goods-sales] 售出事件缺失(事件或事件ID为空), 跳过");
            return;
        }
        writeSkuRows(event, eventId);
        writeSupplyOrderPaid(event, eventId);
    }

    /**
     * 逐 SKU 行落商品销售宽表, 并按该行归属市场 fan-out 落市场销售宽表
     *
     * <p>缺 SKU 主键的行无法归属到商品维度, 告警跳过; 供应商/渠道商为空属正常(平台自营等),
     * 仍写入以便平台口径完整</p>
     */
    private void writeSkuRows(BiOrderGoodsSoldEvent event, String eventId) {
        if (event.getOrderItemList() == null) {
            return;
        }
        LocalDateTime occurredAt = event.getOccurredAt();
        for (BiOrderGoodsSoldItem item : event.getOrderItemList()) {
            if (item == null || item.getSkuId() == null || item.getSpuId() == null) {
                log.warn("[BI][goods-sales] 售出明细缺少商品维度, 跳过: orderId={}, skuOrderId={}, spuId={}, skuId={}",
                        event.getOrderId(), item == null ? null : item.getSkuOrderId(),
                        item == null ? null : item.getSpuId(), item == null ? null : item.getSkuId());
                continue;
            }
            int countDelta = item.getCount() == null ? 0 : item.getCount();
            BigDecimal supplyAmount = yuan(item.getSupplierAmountCent());
            // C 端付款金额取商品成交额(goodsAmount); 行总额 totalAmount 在下单流程未赋值, 不可用
            BigDecimal payAmount = yuan(item.getGoodsAmountCent());
            if (countDelta == 0 && isZero(supplyAmount) && isZero(payAmount)) {
                log.info("[BI][goods-sales] 售出明细增量为 0, 不落库: orderId={}, skuOrderId={}",
                        event.getOrderId(), item.getSkuOrderId());
                continue;
            }
            GoodsSalesDO entity = new GoodsSalesDO();
            entity.setSkuOrderId(item.getSkuOrderId());
            entity.setSpuId(item.getSpuId());
            entity.setSkuId(item.getSkuId());
            entity.setSupplierId(item.getSupplierId());
            entity.setChannelId(event.getChannelId());
            entity.setSalesCount(countDelta);
            entity.setSupplyAmount(supplyAmount);
            entity.setPayAmount(payAmount);
            // 明细键取 SKU 订单行主键(缺失时退化为 SKU 主键): 同单多行各占一行, 重投递仍按行挡住
            eventWriteDomain.write(entity, AccountEnum.Client.ADMIN, null, event.getOrderId(),
                    BiEventType.ADMIN_GOODS_SOLD, occurredAt, eventId + ":" + rowKey(item));

            writeMarketRows(event, item, eventId, countDelta, payAmount, occurredAt);
        }
    }

    /**
     * 按行归属市场 fan-out 落市场销售宽表
     *
     * <p>一个商品可归属多个市场, 归属市场各记一份(跨市场重复计); 未携带市场快照的行只落商品维度。
     * 幂等键额外带市场后缀: 同表唯一键为 {@code event_id}, 同一明细行的多个市场行必须各占一键</p>
     */
    private void writeMarketRows(BiOrderGoodsSoldEvent event, BiOrderGoodsSoldItem item, String eventId,
                                 int countDelta, BigDecimal payAmount, LocalDateTime occurredAt) {
        if (CollUtil.isEmpty(item.getMarketIdList())) {
            return;
        }
        for (Long marketId : new LinkedHashSet<>(item.getMarketIdList())) {
            if (marketId == null) {
                continue;
            }
            MarketGoodsSalesDO entity = new MarketGoodsSalesDO();
            entity.setMarketId(marketId);
            entity.setSpuId(item.getSpuId());
            entity.setSkuId(item.getSkuId());
            entity.setSkuOrderId(item.getSkuOrderId());
            entity.setSalesCount(countDelta);
            entity.setSalesAmount(payAmount);
            eventWriteDomain.write(entity, AccountEnum.Client.ADMIN, null, event.getOrderId(),
                    BiEventType.ADMIN_MARKET_GOODS_SOLD, occurredAt,
                    eventId + ":" + rowKey(item) + MARKET_EVENT_ID_SUFFIX + marketId);
        }
    }

    /**
     * 同一订单按供应商去重, 派生该供应商「本月供货订单 +1」与待办「等待发货 +1」
     *
     * <p>生产端已不再逐供应商投递, 去重由本消费组承担: 同一供应商多 SKU 行只派生一次,
     * 幂等键带供应商后缀</p>
     */
    private void writeSupplyOrderPaid(BiOrderGoodsSoldEvent event, String eventId) {
        if (event.getOrderItemList() == null || event.getOrderId() == null) {
            return;
        }
        Set<Long> supplierIds = new LinkedHashSet<>();
        for (BiOrderGoodsSoldItem item : event.getOrderItemList()) {
            if (item != null && item.getSupplierId() != null) {
                supplierIds.add(item.getSupplierId());
            }
        }
        for (Long supplierId : supplierIds) {
            supplierEventDomain.onSupplyOrderPaid(supplierId, event.getOrderId(), event.getOccurredAt(),
                    eventId + SUPPLIER_EVENT_ID_SUFFIX + supplierId);
        }
    }

    /**
     * 明细行的事件ID后缀: 优先 SKU 订单行主键, 缺失时退化用 SKU 主键(保证同一消息内各行后缀互不相同)
     */
    private String rowKey(BiOrderGoodsSoldItem item) {
        return item.getSkuOrderId() != null ? String.valueOf(item.getSkuOrderId())
                : "sku:" + item.getSkuId();
    }

    /**
     * 金额(分) → 元(null 透传, 无损换算)
     */
    private BigDecimal yuan(Long cent) {
        return cent == null ? null : BigDecimal.valueOf(cent).movePointLeft(2);
    }

    private boolean isZero(BigDecimal amount) {
        return amount == null || amount.signum() == 0;
    }
}