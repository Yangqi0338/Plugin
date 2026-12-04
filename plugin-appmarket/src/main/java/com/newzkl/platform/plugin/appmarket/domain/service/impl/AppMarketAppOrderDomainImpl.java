package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.order.model.event.OrderGoodsSoldEvent;
import com.newzkl.platform.base.biz.order.model.event.OrderGoodsSoldItem;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppGoodsRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppOrderRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketAppOrderDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppGoodsDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderItemDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.support.AppMarketOrderBizSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 应用订单领域服务实现
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class AppMarketAppOrderDomainImpl implements AppMarketAppOrderDomain {

    private final AppMarketAppRepository appMarketAppRepository;
    private final AppMarketAppGoodsRepository appMarketAppGoodsRepository;
    private final AppMarketAppOrderRepository appMarketAppOrderRepository;

    /**
     * 支付成功后匹配应用并落应用订单事实
     *
     * <p>活动类按来源应用直查且要求商品全命中, 模板类按订单商品反查且仅计命中行;
     * 同订单 × 应用已存在时跳过落库, 匹配结果照常返回供权益步骤使用</p>
     *
     * @param event 订单商品售出事件 (支付成功)
     * @return 命中的应用订单列表 (含已落库与已存在), 无命中返回空列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<AppMarketAppOrderDTO> handlePaySuccess(OrderGoodsSoldEvent event) {
        List<AppMarketAppOrderDTO> matched = new ArrayList<>();
        AppMarketAppOrderDTO activityOrder = matchActivity(event);
        if (activityOrder != null) {
            matched.add(activityOrder);
        }
        matched.addAll(matchTemplate(event, matched));
        for (AppMarketAppOrderDTO appOrder : matched) {
            if (!appMarketAppOrderRepository.exists(appOrder.getOrderId(), appOrder.getAppId())) {
                appOrder.setId(appMarketAppOrderRepository.save(appOrder));
            }
        }
        return matched;
    }

    /**
     * 活动类匹配: 按来源应用直查, 不反查生效应用列表
     *
     * @param event 支付成功事件
     * @return 命中的应用订单, 未认领来源/应用不可用/商品未全命中返回 null
     */
    private AppMarketAppOrderDTO matchActivity(OrderGoodsSoldEvent event) {
        if (!AppMarketOrderBizSource.claims(event.getBizType())) {
            return null;
        }
        Long appId = AppMarketOrderBizSource.parseAppId(event.getBizParam());
        if (appId == null) {
            return null;
        }
        AppMarketAppDTO app = appMarketAppRepository.get(appId);
        if (!isAvailableAt(app, event)) {
            return null;
        }
        Set<Long> appGoodsIds = goodsIdsOf(appId);
        List<OrderGoodsSoldItem> items = event.getOrderItemList();
        boolean allHit = CollUtil.isNotEmpty(items)
                && items.stream().allMatch(item -> appGoodsIds.contains(item.getStoreSpuId()));
        if (!allHit) {
            return null;
        }
        return buildAppOrder(event, app, items, app);
    }

    /**
     * 模板类匹配: 按订单商品反查模板应用商品关系, 命中即纳入
     *
     * @param event 支付成功事件
     * @param matched 已命中的来源应用订单 (同应用不重复)
     * @return 命中的模板应用订单列表, 无命中返回空列表
     */
    private List<AppMarketAppOrderDTO> matchTemplate(OrderGoodsSoldEvent event, List<AppMarketAppOrderDTO> matched) {
        List<Long> storeSpuIds = CollUtil.emptyIfNull(event.getOrderItemList()).stream()
                .map(OrderGoodsSoldItem::getStoreSpuId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(storeSpuIds)) {
            return List.of();
        }
        Map<Long, Set<Long>> goodsIdsByApp = new HashMap<>();
        for (AppMarketAppGoodsDTO row : appMarketAppGoodsRepository.listByGoodsIds(storeSpuIds)) {
            goodsIdsByApp.computeIfAbsent(row.getAppId(), key -> new HashSet<>()).add(row.getGoodsId());
        }
        if (goodsIdsByApp.isEmpty()) {
            return List.of();
        }
        Set<Long> matchedAppIds = matched.stream().map(AppMarketAppOrderDTO::getAppId)
                .collect(Collectors.toSet());
        List<AppMarketAppOrderDTO> orders = new ArrayList<>();
        for (AppMarketAppDTO app : appMarketAppRepository.listByIds(new ArrayList<>(goodsIdsByApp.keySet()))) {
            if (app.getAppType() != AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE
                    || matchedAppIds.contains(app.getId())
                    || !isAvailableAt(app, event)) {
                continue;
            }
            Set<Long> hitGoodsIds = goodsIdsByApp.get(app.getId());
            List<OrderGoodsSoldItem> hitItems = event.getOrderItemList().stream()
                    .filter(item -> hitGoodsIds.contains(item.getStoreSpuId()))
                    .toList();
            if (hitItems.isEmpty()) {
                continue;
            }
            orders.add(buildAppOrder(event, app, hitItems, null));
        }
        return orders;
    }

    /**
     * 应用在当前事件下可用: 启用且生效时间不晚于支付时间
     *
     * @param app 应用, 可空
     * @param event 支付成功事件
     * @return 可用返回 true
     */
    private boolean isAvailableAt(AppMarketAppDTO app, OrderGoodsSoldEvent event) {
        if (app == null || app.getStatus() != CommonEnum.YesOrNo.YES) {
            return false;
        }
        LocalDateTime payTime = resolvePayTime(event);
        return app.getEffectiveTime() != null && !app.getEffectiveTime().isAfter(payTime);
    }

    /**
     * 查询应用商品集合
     *
     * @param appId 应用ID
     * @return 铺货表 SPU 行主键集
     */
    private Set<Long> goodsIdsOf(Long appId) {
        Set<Long> goodsIds = new HashSet<>();
        for (AppMarketAppGoodsDTO row : appMarketAppGoodsRepository.listByAppId(appId)) {
            goodsIds.add(row.getGoodsId());
        }
        return goodsIds;
    }

    /**
     * 组装应用订单事实
     *
     * @param event 支付成功事件
     * @param app 命中的应用
     * @param hitItems 命中订单行 (活动类为全量行, 模板类为命中行)
     * @param sourceApp 来源应用, 模板类为 null
     * @return 应用订单
     */
    private AppMarketAppOrderDTO buildAppOrder(OrderGoodsSoldEvent event, AppMarketAppDTO app,
                                               List<OrderGoodsSoldItem> hitItems, AppMarketAppDTO sourceApp) {
        AppMarketAppOrderDTO appOrder = new AppMarketAppOrderDTO();
        appOrder.setOrderId(event.getOrderId());
        appOrder.setOrderNo(event.getOrderNo());
        appOrder.setAppId(app.getId());
        appOrder.setAppType(app.getAppType());
        appOrder.setAccountId(event.getMemberId());
        appOrder.setChannelId(event.getChannelId());
        appOrder.setStoreId(event.getStoreId());
        appOrder.setGoodsAmount(Money.sumBy(hitItems, OrderGoodsSoldItem::getGoodsAmount));
        appOrder.setItemSnapshot(hitItems.stream().map(this::toItemSnapshot).toList());
        if (sourceApp != null) {
            appOrder.setSourceAppType(sourceApp.getAppType());
            appOrder.setSourceAppId(sourceApp.getId());
        }
        if (app.getDetailConfig() != null) {
            appOrder.setSettlementTime(app.getDetailConfig().getSettlementTime());
        }
        appOrder.setStatus(AppMarketEnum.AppOrderStatus.PENDING_SETTLE);
        appOrder.setPayTime(resolvePayTime(event));
        return appOrder;
    }

    /**
     * 订单行转命中明细快照
     *
     * @param item 售出明细行
     * @return 命中明细
     */
    private AppMarketAppOrderItemDTO toItemSnapshot(OrderGoodsSoldItem item) {
        AppMarketAppOrderItemDTO snapshot = new AppMarketAppOrderItemDTO();
        snapshot.setSkuOrderId(item.getSkuOrderId());
        snapshot.setStoreSpuId(item.getStoreSpuId());
        snapshot.setSpuId(item.getSpuId());
        snapshot.setSkuId(item.getSkuId());
        snapshot.setCount(item.getCount());
        snapshot.setGoodsAmount(item.getGoodsAmount());
        return snapshot;
    }

    /**
     * 解析事件支付时间
     *
     * @param event 支付成功事件
     * @return 支付时间, 缺失时以事件发生时间兜底
     */
    private LocalDateTime resolvePayTime(OrderGoodsSoldEvent event) {
        return event.getPayTime() != null ? event.getPayTime() : event.getOccurredAt();
    }
}
