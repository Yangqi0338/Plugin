package com.newzkl.platform.plugin.activity.application.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.activity.application.service.CciActivityGoodsService;
import com.newzkl.platform.plugin.activity.domain.adapt.api.CciStoreGoodsApi;
import com.newzkl.platform.plugin.activity.domain.adapt.api.OrderApi;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityDomain;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityAggregateDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityAwardDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityGoodsDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciAwardAmountDTO;
import com.newzkl.platform.plugin.activity.model.query.CciActivityGoodsSelectQuery;
import com.newzkl.platform.plugin.activity.model.query.CciActivityQuery;
import com.newzkl.platform.plugin.activity.model.query.CciChannelGoodsQuery;
import com.newzkl.platform.plugin.activity.model.req.CciActivityGoodsListReq;
import com.newzkl.platform.plugin.activity.model.res.CciActivityGoodsSelectRes;
import com.newzkl.platform.plugin.activity.model.res.CciActivityGoodsShowRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * C 端 CCI 分销活动商品服务实现 (编排层)
 *
 * <p>活动可用性判定直读 DB, 商品明细不整页缓存;
 * 选品弹窗与活动专区商品信息取铺货侧 (queryDistributions 同源), 不带活动快照</p>
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CciActivityGoodsServiceImpl implements CciActivityGoodsService {

    /**
     * 下单人自返代际 (对齐 {@code CciCommissionDomainImpl} generation 0 口径)
     */
    static final int SELF_GENERATION = 0;

    /**
     * 直推 (一代) 代际 (对齐 {@code CciCommissionDomainImpl} generation 1 口径)
     */
    static final int DIRECT_GENERATION = 1;

    private final CciActivityDomain cciActivityDomain;
    private final CciStoreGoodsApi storeGoodsApi;
    private final OrderApi orderApi;

    @Override
    public Page<CciActivityGoodsSelectRes> select(CciActivityGoodsSelectQuery query) {
        List<Long> activityIds = runningUsableActivityIds();
        if (activityIds.isEmpty()) {
            return new Page<>();
        }
        // 汇总全部进行中活动的有效商品行, 行按渠道商分组富化 (channelId 必带, 同渠道一次 RPC)
        List<CciActivityGoodsDTO> goodsRows = new ArrayList<>();
        activityIds.forEach(activityId -> goodsRows.addAll(cciActivityDomain.listGoods(activityId)));
        if (goodsRows.isEmpty()) {
            return new Page<>();
        }
        List<CciActivityGoodsSelectRes> rows = new ArrayList<>();
        goodsRows.stream()
                .collect(Collectors.groupingBy(CciActivityGoodsDTO::getChannelId, LinkedHashMap::new, Collectors.toList()))
                .forEach((channelId, channelRows) ->
                        rows.addAll(enrichSelectRows(channelId, channelRows, query.getName())));
        // 多渠道合并后统一内存分页
        return pageInMemory(rows, query);
    }

    /**
     * 取全部进行中且当前可用的活动 ID 集
     *
     * <p>状态筛进行中, 再过一遍可用性判定兜底 (进行中但已过结束时间未被定时任务流转的剔除)</p>
     *
     * @return 活动ID集, 无则空集
     */
    private List<Long> runningUsableActivityIds() {
        CciActivityQuery activityQuery = new CciActivityQuery();
        activityQuery.setState(CciActivityEnum.State.RUNNING);
        activityQuery.setNonPaged(true);
        return cciActivityDomain.page(activityQuery).getRecords().stream()
                .map(CciActivityDTO::getId)
                .filter(cciActivityDomain::checkActivityUsable)
                .toList();
    }

    /**
     * 单渠道行富化为选择行 (queryDistributions 同源)
     *
     * <p>铺货行已失 (选品后被取消选品) 的行无法展示, 剔除</p>
     *
     * @param channelId 渠道商ID
     * @param channelRows 该渠道的活动商品行
     * @param name 商品名称模糊, 可空
     * @return 选择行列表, 无可展示行返回空集
     */
    private List<CciActivityGoodsSelectRes> enrichSelectRows(Long channelId, List<CciActivityGoodsDTO> channelRows, String name) {
        CciChannelGoodsQuery channelQuery = buildChannelQuery(channelRows, name, null);
        channelQuery.setChannelId(channelId);
        List<StoreGoodsDetailRpcVO> voList = storeGoodsApi.pageChannelSpuDetail(channelQuery).getRecords();
        Map<Long, StoreGoodsDetailRpcVO> voMap = voList.stream()
                .filter(vo -> vo.getSpuId() != null)
                .collect(Collectors.toMap(StoreGoodsDetailRpcVO::getSpuId, Function.identity(), (a, b) -> a));
        List<CciActivityGoodsSelectRes> rows = new ArrayList<>();
        for (CciActivityGoodsDTO row : channelRows) {
            StoreGoodsDetailRpcVO vo = voMap.get(row.getSpuId());
            if (vo == null) {
                log.info("CCI活动商品缺铺货行, 剔除: goodsRowId={}, spuId={}", row.getId(), row.getSpuId());
                continue;
            }
            rows.add(toSelectRes(vo, row));
        }
        return rows;
    }

    /**
     * 列表内存分页
     *
     * @param rows 全量行
     * @param query 页参来源 (pageNo 1 基)
     * @param <T> 行类型
     * @return 分页结果
     */
    private <T> Page<T> pageInMemory(List<T> rows, PageQuery query) {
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

    @Override
    public List<CciActivityGoodsShowRes> listByIds(CciActivityGoodsListReq req) {
        List<Long> goodsIds = req.getGoodsIds().stream().filter(Objects::nonNull).distinct().toList();
        if (goodsIds.isEmpty()) {
            return List.of();
        }
        List<CciActivityGoodsDTO> goodsRows = cciActivityDomain.listGoodsByIds(goodsIds);
        if (goodsRows.isEmpty()) {
            return List.of();
        }
        // 已购标识批量取一次 (未登录空集短路, 未登录等价未买过全走自返配置), 行装配处按行选配置
        Set<Long> purchasedIds = currentPurchasedGoodsIds(goodsIds);
        Map<Long, CciActivityGoodsShowRes> showMap = new LinkedHashMap<>();
        // 行按活动分组, 不可用活动的行整组剔除; 自返 (gen 0) 与直推 (gen 1) 奖励配置按活动各取一次
        Map<Long, List<CciActivityGoodsDTO>> byActivity = goodsRows.stream()
                .collect(Collectors.groupingBy(CciActivityGoodsDTO::getActivityId, LinkedHashMap::new, Collectors.toList()));
        byActivity.forEach((activityId, rows) -> {
            if (!cciActivityDomain.checkActivityUsable(activityId)) {
                return;
            }
            CciActivityAwardDTO selfAward = generationAward(activityId, SELF_GENERATION);
            CciActivityAwardDTO directAward = generationAward(activityId, DIRECT_GENERATION);
            // 行按渠道商分组富化 (活动商品行 channelId 必带, 正常单渠道一组)
            rows.stream()
                    .collect(Collectors.groupingBy(CciActivityGoodsDTO::getChannelId))
                    .forEach((channelId, channelRows) ->
                            fillChannelRows(activityId, channelId, channelRows, selfAward, directAward, purchasedIds, showMap));
        });
        // 输出顺序与入参 goodsIds 一致
        return goodsIds.stream().map(showMap::get).filter(Objects::nonNull).toList();
    }

    @Override
    public CciAwardAmountDTO selfAwardAmounts(Long activityId, Money sellPrice) {
        CciActivityAwardDTO award = generationAward(activityId, SELF_GENERATION);
        return award == null ? null : calcSelfAward(award, sellPrice);
    }

    /**
     * 当前登录会员已购铺货行集
     *
     * <p>支付过即算退款不回退; 无登录身份返回空集由调用方回填 false, 不发订单域 RPC</p>
     *
     * @param goodsIds 铺货 SPU 行 ID 集
     * @return 已购铺货行 ID 集 (入参子集), 未登录/无已购返回空集
     */
    private Set<Long> currentPurchasedGoodsIds(List<Long> goodsIds) {
        Long accountId = SecurityUtils.getAccountIdOrNull();
        if (accountId == null) {
            return Set.of();
        }
        return orderApi.purchasedStoreGoodsIds(accountId, goodsIds);
    }

    /**
     * 单渠道行富化落展示集
     *
     * @param activityId 活动ID
     * @param channelId 渠道商ID
     * @param channelRows 该渠道的活动商品行
     * @param selfAward 自返 (generation 0) 奖励配置, 可空
     * @param directAward 直推 (generation 1) 奖励配置, 可空
     * @param purchasedIds 当前登录会员已购铺货行 ID 集
     * @param showMap 输出集 (铺货 SPU 行 ID goodsId → 展示行)
     */
    private void fillChannelRows(Long activityId, Long channelId, List<CciActivityGoodsDTO> channelRows,
                                 CciActivityAwardDTO selfAward, CciActivityAwardDTO directAward,
                                 Set<Long> purchasedIds, Map<Long, CciActivityGoodsShowRes> showMap) {
        CciChannelGoodsQuery channelQuery = buildChannelQuery(channelRows, null, null);
        channelQuery.setActivityId(activityId);
        channelQuery.setChannelId(channelId);
        channelQuery.setNonPaged(true);
        List<StoreGoodsDetailRpcVO> voList = storeGoodsApi.pageChannelSpuDetail(channelQuery).getRecords();
        Map<Long, StoreGoodsDetailRpcVO> voMap = voList.stream()
                .filter(vo -> vo.getSpuId() != null)
                .collect(Collectors.toMap(StoreGoodsDetailRpcVO::getSpuId, Function.identity(), (a, b) -> a));
        for (CciActivityGoodsDTO row : channelRows) {
            StoreGoodsDetailRpcVO vo = voMap.get(row.getSpuId());
            if (vo == null) {
                // 铺货行已失 (选品后被取消选品), 无法展示
                log.info("CCI活动商品缺铺货行, 剔除: activityId={}, goodsRowId={}, spuId={}",
                        activityId, row.getId(), row.getSpuId());
                continue;
            }
            CciActivityGoodsShowRes res = TransferUtils.transfer(vo, CciActivityGoodsShowRes::new);
            res.setId(row.getId());
            res.setActivityId(activityId);
            res.setSkuId(row.getSkuId());
            res.setGoodsState(row.getState());
            // 角标按行选配置: 买过走直推 (gen 1), 未买过走自返 (gen 0)
            CciActivityAwardDTO award = purchasedIds.contains(row.getGoodsId()) ? directAward : selfAward;
            fillSelfAward(res, award, vo.getSellPrice());
            showMap.put(row.getGoodsId(), res);
        }
    }

    /**
     * 构建铺货侧查询 (渠道商 + SPU 集去重 + 页参)
     *
     * @param goodsRows 活动商品行
     * @param name 商品名称模糊, 可空
     * @param page 页参来源, 可空 (空取全量)
     * @return 铺货侧查询
     */
    private CciChannelGoodsQuery buildChannelQuery(List<CciActivityGoodsDTO> goodsRows, String name, CciActivityGoodsSelectQuery page) {
        CciChannelGoodsQuery channelQuery = new CciChannelGoodsQuery();
        channelQuery.setChannelId(goodsRows.get(0).getChannelId());
        channelQuery.setSpuIdList(goodsRows.stream().map(CciActivityGoodsDTO::getSpuId).filter(Objects::nonNull).distinct().toList());
        channelQuery.setName(name);
        if (page != null) {
            channelQuery.setPageNo(page.getPageNo());
            channelQuery.setPageSize(page.getPageSize());
        }
        return channelQuery;
    }

    /**
     * 铺货富化行转选择行并回配活动商品行
     *
     * @param vo 铺货富化行
     * @param row 对应活动商品行, 可空
     * @return 选择行, 无对应活动商品行返回 null (调用方剔除)
     */
    private CciActivityGoodsSelectRes toSelectRes(StoreGoodsDetailRpcVO vo, CciActivityGoodsDTO row) {
        if (row == null) {
            log.info("CCI活动商品缺铺货行, 剔除: goodsRowId缺失, spuId={}", vo.getSpuId());
            return null;
        }
        CciActivityGoodsSelectRes res = TransferUtils.transfer(vo, CciActivityGoodsSelectRes::new);
        res.setId(row.getId());
        res.setActivityId(row.getActivityId());
        res.setSkuId(row.getSkuId());
        res.setGoodsState(row.getState());
        return res;
    }

    /**
     * 取活动指定代际的奖励配置
     *
     * @param activityId 活动ID
     * @param generation 代际 (0=自返, 1=直推)
     * @return 该代际奖励配置, 无配置返回 null
     */
    private CciActivityAwardDTO generationAward(Long activityId, int generation) {
        CciActivityAggregateDTO aggregate = cciActivityDomain.detailAggregate(activityId);
        if (aggregate == null || CollUtil.isEmpty(aggregate.getAwards())) {
            log.warn("CCI活动奖励配置缺失, CCI/佣金角标按无配置处理: activityId={}", activityId);
            return null;
        }
        return aggregate.getAwards().stream()
                .filter(item -> item.getGeneration() != null && item.getGeneration() == generation)
                .findFirst()
                .orElse(null);
    }

    /**
     * 按已购切换后的代际奖励配置回填 CCI 与佣金角标 (按单位折算)
     *
     * <p>佣金: PERCENT = 销售价 × 比例 / 100, FIXED = 配置金额直接展示; CCI: FIXED = 固定个数,
     * PERCENT = 销售价 × 比例 / 100 作为个数; 折算口径与 {@code CciCommissionDomainImpl} 发放一致
     * (发放基数是订单实付, 展示基数是销售价, 均为"单价 × 单位口径");
     * 无对应代际配置时两字段显示 0</p>
     *
     * @param res 展示行
     * @param award 已购切换后的代际奖励配置, 可空 (空则 CCI/佣金为 0)
     * @param sellPrice 商品销售价
     */
    private void fillSelfAward(CciActivityGoodsShowRes res, CciActivityAwardDTO award, Money sellPrice) {
        if (award == null) {
            res.setCciAmount(Money.ZERO);
            res.setCommissionAmount(Money.ZERO);
            return;
        }
        CciAwardAmountDTO amounts = calcSelfAward(award, sellPrice);
        res.setCciAmount(amounts.getCciAmount());
        res.setCommissionAmount(amounts.getCommissionAmount());
    }

    /**
     * 按代际奖励配置算展示奖励金额 (按单位折算)
     *
     * <p>佣金: PERCENT = 销售价 × 比例 / 100, FIXED = 配置金额直接展示; CCI: FIXED = 固定个数,
     * PERCENT = 销售价 × 比例 / 100 作为个数; 折算口径与 {@code CciCommissionDomainImpl} 发放一致
     * (发放基数是订单商品金额, 展示基数是单件销售价, 均为"单价 × 单位口径")</p>
     *
     * @param award 代际奖励配置, 非空
     * @param sellPrice 商品销售价
     * @return 奖励金额
     */
    private CciAwardAmountDTO calcSelfAward(CciActivityAwardDTO award, Money sellPrice) {
        CciAwardAmountDTO amounts = new CciAwardAmountDTO();
        // 佣金角标
        CciActivityEnum.AwardUnit commissionUnit = award.getCommissionUnit() == null
                ? CciActivityEnum.AwardUnit.PERCENT : award.getCommissionUnit();
        if (commissionUnit == CciActivityEnum.AwardUnit.FIXED) {
            amounts.setCommissionAmount(award.getCommissionRate() == null ? Money.ZERO : Money.of(award.getCommissionRate()));
        } else {
            amounts.setCommissionAmount(award.getCommissionRate() == null || Money.isNull(sellPrice)
                    ? Money.ZERO : sellPrice.percent(award.getCommissionRate().doubleValue()));
        }
        // CCI 角标
        CciActivityEnum.AwardUnit cciUnit = award.getCciUnit() == null
                ? CciActivityEnum.AwardUnit.FIXED : award.getCciUnit();
        if (cciUnit == CciActivityEnum.AwardUnit.PERCENT) {
            amounts.setCciAmount(award.getCciRate() == null || Money.isNull(sellPrice)
                    ? Money.ZERO : sellPrice.percent(award.getCciRate().doubleValue()));
        } else {
            amounts.setCciAmount(Money.isNull(award.getCciAmount()) ? Money.ZERO : award.getCciAmount());
        }
        return amounts;
    }
}
