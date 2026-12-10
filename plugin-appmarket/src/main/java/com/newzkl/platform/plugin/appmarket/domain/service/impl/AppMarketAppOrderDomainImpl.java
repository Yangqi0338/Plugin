package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.order.model.event.OrderGoodsSoldEvent;
import com.newzkl.platform.base.biz.order.model.event.OrderGoodsSoldItem;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppGoodsRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppOrderRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketAppOrderDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.support.AppMarketStoreScopeSupport;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppGoodsDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderItemDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardScopeConfig;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.support.AppMarketOrderBizSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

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
     * <p>订单归属互斥: 携带活动来源的订单只按活动应用匹配, 商品全命中才生成应用订单;
     * 其余订单只按店铺模板应用匹配, 按商品区间命中订单行; 同订单 × 应用已存在时跳过落库,
     * 匹配结果照常返回供权益步骤使用</p>
     *
     * @param event 订单商品售出事件 (支付成功)
     * @return 命中的应用订单 (含已落库与已存在), 无命中返回 null
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppMarketAppOrderDTO handlePaySuccess(OrderGoodsSoldEvent event) {
        AppMarketAppOrderDTO appOrder;
        if (AppMarketOrderBizSource.claims(event.getBizType())) {
            // 订单归属活动应用, 不再匹配店铺模板应用
            appOrder = matchActivity(event);
        } else {
            appOrder = matchTemplate(event);
        }
        if (appOrder == null) {
            return null;
        }
        if (!appMarketAppOrderRepository.exists(appOrder.getOrderId(), appOrder.getAppId())) {
            appOrder.setId(appMarketAppOrderRepository.save(appOrder));
        }
        return appOrder;
    }

    /**
     * 活动类匹配: 按来源应用直查, 不反查生效应用列表
     *
     * @param event 支付成功事件 (已确认携带活动来源)
     * @return 命中的应用订单, 来源参数非法/应用不可用/商品未全命中返回 null
     */
    private AppMarketAppOrderDTO matchActivity(OrderGoodsSoldEvent event) {
        Long appId = AppMarketOrderBizSource.parseAppId(event.getBizParam());
        if (appId == null) {
            return null;
        }
        AppMarketAppDTO app = appMarketAppRepository.get(appId);
        if (!isAvailableAt(app, event)
                || !AppMarketStoreScopeSupport.allows(app.getDetailConfig(), event.getStoreId())) {
            return null;
        }
        Set<Long> appGoodsIds = goodsIdsOf(appId);
        List<OrderGoodsSoldItem> items = event.getOrderItemList();
        boolean allHit = CollUtil.isNotEmpty(items)
                && items.stream().allMatch(item -> appGoodsIds.contains(item.getStoreSpuId()));
        if (!allHit) {
            return null;
        }
        return buildAppOrder(event, app, items, app,
                findScopeConfig(app, AppMarketEnum.RewardScopeType.GOODS));
    }

    /**
     * 模板类匹配: 按支付时间取启用且在生效期内的模板应用, 按配置作用域判定命中
     *
     * <p>配置指定商品作用域且任一行商品命中其商品集合时归指定商品 (全行纳入事实); 否则配置
     * 门店所有商品作用域时归该作用域; 均不满足不命中。TODO 当期仅支持单模板, 取查询结果
     * 第一条参与匹配; 多模板的命中优先级、合并规则等待后续需求明确后再实现</p>
     *
     * @param event 支付成功事件 (未携带活动来源)
     * @return 命中的模板应用订单, 无模板/未命中返回 null
     */
    private AppMarketAppOrderDTO matchTemplate(OrderGoodsSoldEvent event) {
        List<OrderGoodsSoldItem> items = CollUtil.emptyIfNull(event.getOrderItemList());
        if (CollUtil.isEmpty(items)) {
            return null;
        }
        AppMarketAppDTO template = CollUtil.getFirst(
                appMarketAppRepository.listEffectiveTemplates(resolvePayTime(event)));
        if (template == null || !isAvailableAt(template, event)
                || !AppMarketStoreScopeSupport.allows(template.getDetailConfig(), event.getStoreId())) {
            return null;
        }
        AppMarketRewardScopeConfig scopeConfig = resolveTemplateScopeConfig(template, items);
        if (scopeConfig == null) {
            return null;
        }
        return buildAppOrder(event, template, items, null, scopeConfig);
    }

    /**
     * 解析模板订单归属作用域配置
     *
     * <p>配置指定商品作用域且任一行商品命中其商品集合时归指定商品; 未配置指定商品作用域时
     * 不查应用商品关系; 否则配置门店所有商品作用域时归该作用域</p>
     *
     * @param template 模板应用
     * @param items 订单商品行
     * @return 归属作用域配置, 无可归属作用域返回 null
     */
    private AppMarketRewardScopeConfig resolveTemplateScopeConfig(AppMarketAppDTO template,
                                                                  List<OrderGoodsSoldItem> items) {
        AppMarketRewardScopeConfig goodsScope = findScopeConfig(template, AppMarketEnum.RewardScopeType.GOODS);
        if (goodsScope != null) {
            Set<Long> appGoodsIds = goodsIdsOf(template.getId());
            boolean anyLineHit = items.stream().anyMatch(item -> appGoodsIds.contains(item.getStoreSpuId()));
            if (anyLineHit) {
                return goodsScope;
            }
        }
        return findScopeConfig(template, AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL);
    }

    /**
     * 从应用配置中查找指定作用域
     *
     * @param app 应用
     * @param scopeType 作用域类型
     * @return 命中的作用域配置, 未配置返回 null
     */
    private AppMarketRewardScopeConfig findScopeConfig(AppMarketAppDTO app,
                                                       AppMarketEnum.RewardScopeType scopeType) {
        if (app.getDetailConfig() == null || CollUtil.isEmpty(app.getDetailConfig().getRewardScopes())) {
            return null;
        }
        return app.getDetailConfig().getRewardScopes().stream()
                .filter(scope -> scope.getScopeType() == scopeType)
                .findFirst()
                .orElse(null);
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
     * @param hitItems 命中订单行 (活动类为全量行, 模板类为全量订单行)
     * @param sourceApp 来源应用, 模板类为 null
     * @param scopeConfig 归属作用域奖励配置快照 (含作用域类型), 可空 (活动应用配置缺失时)
     * @return 应用订单
     */
    private AppMarketAppOrderDTO buildAppOrder(OrderGoodsSoldEvent event, AppMarketAppDTO app,
                                               List<OrderGoodsSoldItem> hitItems, AppMarketAppDTO sourceApp,
                                               AppMarketRewardScopeConfig scopeConfig) {
        AppMarketAppOrderDTO appOrder = new AppMarketAppOrderDTO();
        appOrder.setOrderId(event.getOrderId());
        appOrder.setOrderNo(event.getOrderNo());
        appOrder.setAppId(app.getId());
        appOrder.setAppType(app.getAppType());
        appOrder.setScopeSnapshot(settlementSnapshot(scopeConfig));
        appOrder.setAccountId(event.getMemberId());
        appOrder.setChannelId(event.getChannelId());
        appOrder.setStoreId(event.getStoreId());
        appOrder.setGoodsAmount(Money.sumBy(hitItems, OrderGoodsSoldItem::getGoodsAmount));
        appOrder.setItemSnapshot(hitItems.stream().map(this::toItemSnapshot).toList());
        appOrder.setSpuIds(hitItems.stream()
                .map(OrderGoodsSoldItem::getSpuId)
                .filter(Objects::nonNull)
                .distinct()
                .toList());
        if (sourceApp != null) {
            appOrder.setSourceAppType(sourceApp.getAppType());
            appOrder.setSourceAppId(sourceApp.getId());
        }
        if (app.getDetailConfig() != null) {
            appOrder.setSettlementTime(app.getDetailConfig().getSettlementTime());
            appOrder.setRefundRestrictions(app.getDetailConfig().getRefundRestrictions());
        }
        appOrder.setStatus(AppMarketEnum.AppOrderStatus.PENDING_SETTLE);
        appOrder.setPayTime(resolvePayTime(event));
        return appOrder;
    }

    /**
     * 构建订单归属作用域快照
     *
     * <p>订单已确定奖励规则, 快照不携带指定商品集合; 复制后置空, 不与应用配置对象共享引用</p>
     *
     * @param scopeConfig 归属作用域配置, 可空
     * @return 作用域快照, 入参为空返回 null
     */
    private AppMarketRewardScopeConfig settlementSnapshot(AppMarketRewardScopeConfig scopeConfig) {
        if (scopeConfig == null) {
            return null;
        }
        AppMarketRewardScopeConfig snapshot =
                TransferUtils.transfer(scopeConfig, AppMarketRewardScopeConfig.class);
        snapshot.setStoreGoodsIds(null);
        return snapshot;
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
