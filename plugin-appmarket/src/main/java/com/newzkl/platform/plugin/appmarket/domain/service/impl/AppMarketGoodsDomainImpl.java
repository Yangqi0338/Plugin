package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.cci.service.CciIncomeDomain;
import com.newzkl.platform.base.biz.finance.model.cci.req.CciIncomePreviewReq;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.market.FissionEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketStoreGoodsApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppGoodsRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppOrderRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketGoodsDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDetailConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppGoodsDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderItemDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketGoodsCardItemDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardScopeConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRoleReward;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketGoodsSelectQuery;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketGoodsCardRes;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketGoodsSelectRes;
import com.newzkl.platform.plugin.appmarket.model.support.AppMarketOrderBizSource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 应用市场商品领域服务实现
 *
 * <p>选品数据源为启用且已生效应用的商品配置, 经铺货侧富化后按「应用 × 商品」出行;
 * 铺货行失效的行剔除, 多渠道合并后统一内存分页</p>
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppMarketGoodsDomainImpl implements AppMarketGoodsDomain {

    /**
     * 选品候选关系行上限
     * @ext 全量富化的峰值内存护栏, 超出截断不报错
     */
    static final int SELECT_CANDIDATE_LIMIT = 2000;

    private final AppMarketAppRepository appMarketAppRepository;
    private final AppMarketAppGoodsRepository appMarketAppGoodsRepository;
    private final AppMarketAppOrderRepository appMarketAppOrderRepository;
    private final AppMarketStoreGoodsApi appMarketStoreGoodsApi;
    private final CciIncomeDomain cciIncomeDomain;

    @Override
    public Page<AppMarketGoodsSelectRes> select(AppMarketGoodsSelectQuery query) {
        List<AppMarketAppDTO> apps = appMarketAppRepository.listEffectiveApps(query.getAppType(), query.getAppId());
        if (CollUtil.isEmpty(apps)) {
            return new Page<>();
        }
        Map<Long, AppMarketAppDTO> appMap = apps.stream()
                .collect(Collectors.toMap(AppMarketAppDTO::getId, Function.identity(), (a, b) -> a));
        List<AppMarketAppGoodsDTO> goodsRows = appMarketAppGoodsRepository.listByAppIds(
                new ArrayList<>(appMap.keySet()), SELECT_CANDIDATE_LIMIT);
        if (CollUtil.isEmpty(goodsRows)) {
            return new Page<>();
        }
        // 铺货富化一次取全量 (应用 × 商品数量有限), 按 goodsId 建映射
        List<Long> goodsIds = goodsRows.stream()
                .map(AppMarketAppGoodsDTO::getGoodsId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, StoreGoodsDetailRpcVO> voMap = appMarketStoreGoodsApi.listDetailByGoodsIds(goodsIds).stream()
                .filter(vo -> vo.getGoodsId() != null)
                .collect(Collectors.toMap(StoreGoodsDetailRpcVO::getGoodsId, Function.identity(), (a, b) -> a));
        List<AppMarketGoodsSelectRes> rows = new ArrayList<>();
        for (AppMarketAppGoodsDTO row : goodsRows) {
            StoreGoodsDetailRpcVO vo = voMap.get(row.getGoodsId());
            if (vo == null) {
                // 铺货行已失 (选品后被取消铺货), 无法展示
                log.info("应用市场选品缺铺货行, 剔除: appId={}, goodsId={}", row.getAppId(), row.getGoodsId());
                continue;
            }
            if (StrUtil.isNotBlank(query.getName()) && !StrUtil.containsIgnoreCase(vo.getSpuName(), query.getName())) {
                continue;
            }
            AppMarketGoodsSelectRes res = TransferUtils.transfer(vo, AppMarketGoodsSelectRes::new);
            AppMarketAppDTO app = appMap.get(row.getAppId());
            res.setAppId(row.getAppId());
            res.setAppName(app == null ? null : app.getName());
            res.setAppType(app == null ? null : app.getAppType());
            res.setEffectiveTime(app == null ? null : app.getEffectiveTime());
            rows.add(res);
        }
        return pageInMemory(rows, query);
    }

    @Override
    public List<AppMarketGoodsCardRes> listCards(List<AppMarketGoodsCardItemDTO> items) {
        if (CollUtil.isEmpty(items)) {
            return List.of();
        }
        // 去重保序: 重复的 (appId, goodsId) 只返回一行
        List<AppMarketGoodsCardItemDTO> distinctItems = new ArrayList<>(new LinkedHashSet<>(items));
        List<Long> appIds = distinctItems.stream().map(AppMarketGoodsCardItemDTO::getAppId).distinct().toList();
        LocalDateTime now = LocalDateTime.now();
        Map<Long, AppMarketAppDTO> appMap = appMarketAppRepository.listByIds(appIds).stream()
                .filter(app -> app.getStatus() == CommonEnum.YesOrNo.YES)
                .filter(app -> app.getEffectiveTime() != null && !app.getEffectiveTime().isAfter(now))
                .collect(Collectors.toMap(AppMarketAppDTO::getId, Function.identity(), (a, b) -> a));
        if (appMap.isEmpty()) {
            return List.of();
        }
        Set<String> ownedKeys = appMarketAppGoodsRepository.listByAppIds(new ArrayList<>(appMap.keySet())).stream()
                .map(row -> goodsKey(row.getAppId(), row.getGoodsId()))
                .collect(Collectors.toSet());
        List<AppMarketGoodsCardItemDTO> ownedItems = distinctItems.stream()
                .filter(item -> appMap.containsKey(item.getAppId())
                        && ownedKeys.contains(goodsKey(item.getAppId(), item.getGoodsId())))
                .toList();
        if (ownedItems.isEmpty()) {
            return List.of();
        }
        List<Long> goodsIds = ownedItems.stream().map(AppMarketGoodsCardItemDTO::getGoodsId).distinct().toList();
        Map<Long, StoreGoodsDetailRpcVO> voMap = appMarketStoreGoodsApi.listDetailByGoodsIds(goodsIds).stream()
                .filter(vo -> vo.getGoodsId() != null)
                .collect(Collectors.toMap(StoreGoodsDetailRpcVO::getGoodsId, Function.identity(), (a, b) -> a));
        List<AppMarketGoodsCardItemDTO> validItems = ownedItems.stream()
                .filter(item -> voMap.containsKey(item.getGoodsId()))
                .toList();
        if (validItems.isEmpty()) {
            return List.of();
        }
        return buildCardRows(validItems, appMap, voMap, purchasedGoodsByApp(validItems));
    }

    /**
     * 当前登录会员在各应用下的已购商品集
     *
     * <p>应用订单行存在即已支付 (退款不冲正), 以 itemSnapshot 的铺货行匹配已购;
     * 未登录返回空集, 全部按未购处理</p>
     *
     * @param items 有效查询项
     * @return 应用ID → 已购铺货行ID集
     */
    private Map<Long, Set<Long>> purchasedGoodsByApp(List<AppMarketGoodsCardItemDTO> items) {
        Long accountId = SecurityUtils.getAccountIdOrNull();
        if (accountId == null) {
            return Map.of();
        }
        List<Long> appIds = items.stream().map(AppMarketGoodsCardItemDTO::getAppId).distinct().toList();
        Map<Long, Set<Long>> result = new HashMap<>();
        for (AppMarketAppOrderDTO order : appMarketAppOrderRepository.listByAccountIdAndAppIds(accountId, appIds)) {
            if (order.getAppId() == null || order.getItemSnapshot() == null) {
                continue;
            }
            Set<Long> goodsSet = result.computeIfAbsent(order.getAppId(), key -> new HashSet<>());
            order.getItemSnapshot().stream()
                    .map(AppMarketAppOrderItemDTO::getStoreSpuId)
                    .filter(Objects::nonNull)
                    .forEach(goodsSet::add);
        }
        return result;
    }

    /**
     * 组装商品卡行 (角标 + 下单上下文)
     *
     * <p>CCI 角标批量走只读预览: 不写资金池、不落换算记录; 预览配置非法时整批按 0 展示, 请求不失败</p>
     *
     * @param items 有效查询项 (顺序即输出顺序)
     * @param appMap 应用映射
     * @param voMap 铺货富化映射
     * @param purchasedGoodsByApp 应用内已购商品集
     * @return 商品卡行
     */
    private List<AppMarketGoodsCardRes> buildCardRows(List<AppMarketGoodsCardItemDTO> items,
                                                      Map<Long, AppMarketAppDTO> appMap,
                                                      Map<Long, StoreGoodsDetailRpcVO> voMap,
                                                      Map<Long, Set<Long>> purchasedGoodsByApp) {
        List<Money> jindouAmounts = new ArrayList<>(items.size());
        List<BigDecimal> quantities = new ArrayList<>(Collections.nCopies(items.size(), zeroQuantity()));
        List<Money> previewAmounts = new ArrayList<>();
        List<Integer> previewIndexes = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            AppMarketGoodsCardItemDTO item = items.get(i);
            StoreGoodsDetailRpcVO vo = voMap.get(item.getGoodsId());
            boolean purchased = purchasedGoodsByApp.getOrDefault(item.getAppId(), Set.of()).contains(item.getGoodsId());
            AppMarketRoleReward role = roleReward(appMap.get(item.getAppId()), purchased);
            Money sellPrice = vo.getSellPrice();
            Money jindou = role == null || role.getJindouRatio() == null || Money.isNull(sellPrice)
                    ? Money.ZERO : sellPrice.percent(role.getJindouRatio().doubleValue());
            Money cciAmount = role == null || role.getCciRatio() == null || Money.isNull(sellPrice)
                    ? Money.ZERO : sellPrice.percent(role.getCciRatio().doubleValue());
            jindouAmounts.add(jindou);
            if (cciAmount.greaterThan(Money.ZERO)) {
                previewIndexes.add(i);
                previewAmounts.add(cciAmount);
            }
        }
        if (!previewAmounts.isEmpty()) {
            previewQuantities(previewAmounts, previewIndexes, quantities);
        }
        List<AppMarketGoodsCardRes> rows = new ArrayList<>(items.size());
        for (int i = 0; i < items.size(); i++) {
            AppMarketGoodsCardItemDTO item = items.get(i);
            AppMarketGoodsCardRes res = TransferUtils.transfer(voMap.get(item.getGoodsId()), AppMarketGoodsCardRes::new);
            res.setAppId(item.getAppId());
            res.setJindouAmount(jindouAmounts.get(i));
            res.setCciQuantity(quantities.get(i));
            res.setBizType(AppMarketOrderBizSource.BIZ_TYPE);
            res.setBizParam(AppMarketOrderBizSource.buildBizParam(item.getAppId()));
            rows.add(res);
        }
        return rows;
    }

    /**
     * 批量只读预览 CCI 数量
     *
     * <p>配置非法时整批按 0 展示并告警, 不影响其余角标与请求结果</p>
     *
     * @param amounts 待预览金额 (与 indexes 一一对应)
     * @param indexes 在输出列表中的位置
     * @param quantities 输出数量列表 (原地回填)
     */
    private void previewQuantities(List<Money> amounts, List<Integer> indexes, List<BigDecimal> quantities) {
        CciIncomePreviewReq previewReq = new CciIncomePreviewReq();
        previewReq.setAmounts(amounts);
        try {
            List<BigDecimal> previewed = cciIncomeDomain.preview(previewReq).getQuantities();
            for (int i = 0; i < indexes.size(); i++) {
                quantities.set(indexes.get(i), previewed.get(i));
            }
        } catch (BusinessException e) {
            log.warn("应用市场商品卡 CCI 只读预览失败, 角标按 0 展示: {}", e.getMessage());
        }
    }

    /**
     * 取应用指定角色的奖励配置
     *
     * <p>未购按报单者 (ORDER_USER), 已购按直推 (DIRECT_PARENT); 配置缺失返回 null 由调用方按 0 展示</p>
     *
     * @param app 应用
     * @param purchased 是否已购
     * @return 角色奖励配置, 缺失返回 null
     */
    private AppMarketRoleReward roleReward(AppMarketAppDTO app, boolean purchased) {
        AppMarketAppDetailConfig detailConfig = app == null ? null : app.getDetailConfig();
        if (detailConfig == null || CollUtil.isEmpty(detailConfig.getRewardScopes())) {
            return null;
        }
        AppMarketRewardScopeConfig scope = detailConfig.getRewardScopes().stream()
                .filter(item -> item.getScopeType() == AppMarketEnum.RewardScopeType.GOODS)
                .findFirst()
                .orElse(null);
        if (scope == null || CollUtil.isEmpty(scope.getRoleRewards())) {
            return null;
        }
        FissionEnum.Role target = purchased ? FissionEnum.Role.DIRECT_PARENT : FissionEnum.Role.ORDER_USER;
        return scope.getRoleRewards().stream()
                .filter(item -> item.getRole() == target)
                .findFirst()
                .orElse(null);
    }

    /**
     * 应用 × 商品唯一键
     *
     * @param appId 应用ID
     * @param goodsId 铺货行ID
     * @return 复合键文本
     */
    private String goodsKey(Long appId, Long goodsId) {
        return appId + "_" + goodsId;
    }

    /**
     * 零数量 (两位小数)
     *
     * @return 0.00
     */
    private BigDecimal zeroQuantity() {
        return BigDecimal.ZERO.setScale(2);
    }

    /**
     * 列表内存分页
     *
     * @param rows 全量行
     * @param query 页参来源 (pageNo 1 基)
     * @param <T> 行类型
     * @return 分页结果
     */
    private <T> Page<T> pageInMemory(List<T> rows, BizPageQuery query) {
        Page<T> result = new Page<>(query.getPageNo(), query.getPageSize(), rows.size());
        if (query.isNonPaged()) {
            result.setRecords(rows);
            return result;
        }
        int from = Math.min((query.getPageNo() - 1) * query.getPageSize(), rows.size());
        int to = Math.min(from + query.getPageSize(), rows.size());
        result.setRecords(rows.subList(from, to));
        return result;
    }
}
