package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SkuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.SkuOrderDTO;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.RefundQuery;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreAccountRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.plugin.bi.domain.adapt.api.MmtHomeCurrentValueApi;
import com.newzkl.platform.plugin.bi.model.dto.MmtSpuBrief;
import com.newzkl.platform.plugin.bi.model.dto.MmtStoreBrief;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * MMT 首页当前值出站端口实现
 */
@Component
@RequiredArgsConstructor
public class MmtHomeCurrentValueApiImpl implements MmtHomeCurrentValueApi {

    private final StoreRepository storeRepository;

    private final StoreGoodsRepository storeGoodsRepository;

    private final StoreAccountRepository storeAccountRepository;

    private final SpuRepository spuRepository;

    private final OrderRepository orderRepository;

    private final RefundRepository refundRepository;

    @Override
    public int storeCount() {
        List<StoreDTO> stores = storeRepository.storeList(new StoreQuery());
        if (stores == null) {
            return 0;
        }
        return Math.toIntExact(stores.stream()
                .filter(Objects::nonNull)
                .map(StoreDTO::getId)
                .filter(Objects::nonNull)
                .distinct()
                .count());
    }

    @Override
    public Map<Long, MmtSpuBrief> spuBriefs(Collection<Long> spuIds) {
        Map<Long, MmtSpuBrief> result = new HashMap<>();
        if (CollUtil.isEmpty(spuIds)) {
            return result;
        }
        SpuQuery query = new SpuQuery();
        query.setIdList(new ArrayList<>(new HashSet<>(spuIds)));
        query.resetQueryList();
        List<SpuDTO> spus = spuRepository.listSelect(query);
        if (spus == null) {
            return result;
        }
        for (SpuDTO spu : spus) {
            if (spu == null || spu.getId() == null) {
                continue;
            }
            MmtSpuBrief brief = new MmtSpuBrief();
            brief.setSpuId(spu.getId());
            brief.setName(spu.getName());
            brief.setImage(spu.getImg());
            result.put(spu.getId(), brief);
        }
        return result;
    }

    @Override
    public Map<Long, MmtStoreBrief> storeBriefs(Collection<Long> storeIds, Long currentAccountId) {
        Map<Long, MmtStoreBrief> result = new HashMap<>();
        if (CollUtil.isEmpty(storeIds)) {
            return result;
        }
        StoreQuery query = new StoreQuery();
        query.setIdList(new ArrayList<>(new HashSet<>(storeIds)));
        List<StoreDTO> stores = storeRepository.storeList(query);
        if (stores == null) {
            return result;
        }
        for (StoreDTO store : stores) {
            if (store == null || store.getId() == null) {
                continue;
            }
            MmtStoreBrief brief = new MmtStoreBrief();
            brief.setStoreId(store.getId());
            brief.setStoreCode(String.valueOf(store.getId()));
            brief.setName(store.getName());
            brief.setLogo(store.getLogo());
            brief.setSelfOperated(currentAccountId != null && currentAccountId.equals(store.getChannelId()));
            result.put(store.getId(), brief);
        }
        return result;
    }

    @Override
    public Map<Long, Integer> listedGoodsCount(Collection<Long> storeIds) {
        Map<Long, Integer> result = new HashMap<>();
        if (CollUtil.isEmpty(storeIds)) {
            return result;
        }
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setStoreIds(new ArrayList<>(new HashSet<>(storeIds)));
        query.setDataType(StoreGoodsEnum.Type.SPU);
        query.setState(StoreGoodsEnum.State.LISTED);
        List<StoreGoodsDTO> rows = storeGoodsRepository.queryDistributionsList(query);
        if (CollUtil.isEmpty(rows)) {
            return result;
        }
        Map<Long, Set<Long>> spuIdsByStore = new HashMap<>();
        for (StoreGoodsDTO row : rows) {
            if (row == null || row.getStoreId() == null || row.getSpuId() == null) {
                continue;
            }
            spuIdsByStore.computeIfAbsent(row.getStoreId(), key -> new HashSet<>()).add(row.getSpuId());
        }
        spuIdsByStore.forEach((storeId, ids) -> result.put(storeId, ids.size()));
        return result;
    }

    @Override
    public Map<Long, Integer> memberCount(Collection<Long> storeIds) {
        if (CollUtil.isEmpty(storeIds)) {
            return new HashMap<>();
        }
        Map<Long, Integer> counts = storeAccountRepository.storeAccountCount(new ArrayList<>(new HashSet<>(storeIds)));
        return counts == null ? new HashMap<>() : counts;
    }

    @Override
    public int waitDeliveryOrderCount() {
        OrderQuery query = new OrderQuery();
        query.setOrderType(OrderEnum.OrderType.MEMBER);
        query.setOrderState(OrderEnum.State.WAIT_DELIVER);
        Integer count = orderRepository.orderCount(query);
        return count == null ? 0 : count;
    }

    @Override
    public int overdueOrderCount(LocalDateTime now) {
        OrderQuery query = new OrderQuery();
        query.setOrderType(OrderEnum.OrderType.MEMBER);
        query.setOrderState(OrderEnum.State.WAIT_DELIVER);
        Page<OrderDTO> page = orderRepository.orderList(query);
        List<OrderDTO> orders = page == null ? null : page.getRecords();
        if (CollUtil.isEmpty(orders)) {
            return 0;
        }
        Map<String, LocalDateTime> payTimeByOrder = new HashMap<>();
        for (OrderDTO order : orders) {
            if (order != null && order.getOrderNo() != null && order.getPayTime() != null) {
                payTimeByOrder.put(order.getOrderNo(), order.getPayTime());
            }
        }
        if (payTimeByOrder.isEmpty()) {
            return 0;
        }
        List<SkuOrderDTO> skuOrders = orderRepository.skuOrderListByOrderNos(
                new ArrayList<>(payTimeByOrder.keySet()));
        if (CollUtil.isEmpty(skuOrders)) {
            return 0;
        }
        List<Long> spuIds = skuOrders.stream()
                .filter(Objects::nonNull)
                .map(SkuOrderDTO::getSpuId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (spuIds.isEmpty()) {
            return 0;
        }
        SpuQuery spuQuery = new SpuQuery();
        spuQuery.setIdList(new ArrayList<>(spuIds));
        spuQuery.resetQueryList();
        List<SpuDTO> spus = spuRepository.listSelect(spuQuery);
        if (CollUtil.isEmpty(spus)) {
            return 0;
        }
        Map<Long, Integer> maxDeliverDayBySpu = new HashMap<>();
        for (SpuDTO spu : spus) {
            if (spu != null && spu.getId() != null && spu.getMaxDeliverDay() != null) {
                maxDeliverDayBySpu.put(spu.getId(), spu.getMaxDeliverDay());
            }
        }
        Set<String> overdueOrders = new HashSet<>();
        for (SkuOrderDTO skuOrder : skuOrders) {
            if (skuOrder == null) {
                continue;
            }
            LocalDateTime payTime = payTimeByOrder.get(skuOrder.getOrderNo());
            Integer maxDeliverDay = maxDeliverDayBySpu.get(skuOrder.getSpuId());
            if (payTime == null || maxDeliverDay == null || fullyDelivered(skuOrder)
                    || OrderEnum.State.CLOSE == skuOrder.getOrderState()) {
                continue;
            }
            if (payTime.plusDays(maxDeliverDay).isBefore(now)) {
                overdueOrders.add(skuOrder.getOrderNo());
            }
        }
        return overdueOrders.size();
    }

    @Override
    public int refundingOrderCount() {
        RefundQuery query = new RefundQuery();
        query.setOrderType(OrderEnum.OrderType.MEMBER);
        query.setRefundStateList(List.copyOf(RefundEnum.State.getRefundingStates()));
        Integer count = refundRepository.countRefund(query);
        return count == null ? 0 : count;
    }

    @Override
    public int soldOutGoodsCount() {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setDataType(StoreGoodsEnum.Type.SPU);
        query.setState(StoreGoodsEnum.State.LISTED);
        List<StoreGoodsDTO> rows = storeGoodsRepository.queryDistributionsList(query);
        if (CollUtil.isEmpty(rows)) {
            return 0;
        }
        List<Long> spuIds = rows.stream()
                .filter(Objects::nonNull)
                .map(StoreGoodsDTO::getSpuId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (spuIds.isEmpty()) {
            return 0;
        }
        SkuQuery skuQuery = new SkuQuery();
        skuQuery.setSpuIdList(new ArrayList<>(spuIds));
        skuQuery.resetQueryList();
        Page<SkuDTO> skuPage = spuRepository.querySkuPage(skuQuery);
        List<SkuDTO> skus = skuPage == null ? null : skuPage.getRecords();
        if (CollUtil.isEmpty(skus)) {
            return 0;
        }
        Map<Long, Integer> stockBySpu = new HashMap<>();
        for (SkuDTO sku : skus) {
            if (sku != null && sku.getSpuId() != null && sku.getStock() != null) {
                stockBySpu.merge(sku.getSpuId(), sku.getStock(), Integer::sum);
            }
        }
        int soldOut = 0;
        for (StoreGoodsDTO row : rows) {
            if (row == null) {
                continue;
            }
            Integer stock = stockBySpu.get(row.getSpuId());
            if (stock != null && stock <= 0) {
                soldOut++;
            }
        }
        return soldOut;
    }

    private boolean fullyDelivered(SkuOrderDTO skuOrder) {
        return skuOrder.getCount() != null && skuOrder.getDeliverCount() != null
                && skuOrder.getDeliverCount() >= skuOrder.getCount();
    }
}
