package com.newzkl.platform.plugin.activity.application.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.activity.application.service.CciActivityService;
import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsApi;
import com.newzkl.platform.plugin.activity.domain.adapt.api.CciStoreGoodsApi;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityDomain;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityAggregateDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityGoodsDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciChannelGoodsDTO;
import com.newzkl.platform.plugin.activity.model.query.CciActivityQuery;
import com.newzkl.platform.plugin.activity.model.query.CciChannelGoodsQuery;
import com.newzkl.platform.plugin.activity.model.req.CciActivitySaveReq;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * CCI 分销活动管理端服务实现 (编排层)
 *
 * <p>详情商品行实时信息取铺货侧 + 商品中心 (queryDistributions 同源口径), 不存活动快照</p>
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CciActivityServiceImpl implements CciActivityService {

    private final CciActivityDomain cciActivityDomain;
    private final CciStoreGoodsApi storeGoodsApi;
    private final GoodsApi goodsApi;

    @Override
    public Page<CciActivityDTO> page(CciActivityQuery query) {
        Page<CciActivityDTO> page = cciActivityDomain.page(query);
        page.getRecords().forEach(row -> row.setGoodsCount(cciActivityDomain.goodsCount(row.getId())));
        return page;
    }

    @Override
    public CciActivityAggregateDTO detail(Long id) {
        CciActivityAggregateDTO aggregate = cciActivityDomain.detailAggregate(id);
        if (aggregate == null) {
            throw new PlatformException(BaseErrorCode.CUSTOM, "CCI分销活动不存在");
        }
        aggregate.setGoods(enrichGoods(cciActivityDomain.listGoods(id)));
        return aggregate;
    }

    /**
     * 活动商品行富化铺货侧/商品中心实时信息 (参考 queryDistributions 组装口径)
     *
     * <p>四路批量取数: ①铺货侧 (按渠道, 名称/主图/销售价/销量/SPU状态, 缺铺货行剔除);
     * ②商品中心 SPU (编号/类目/三组价格区间/建议零售价); ③商品中心 SKU 库存求和;
     * ④商品标签服务按当前登录者身份过滤回填。
     * 铺货行已失 (选品后被取消选品) 的行无法展示, 剔除</p>
     *
     * @param goodsRows 活动商品行
     * @return 富化后的行 (缺铺货行已剔除), 无行返回空集
     */
    private List<CciActivityGoodsDTO> enrichGoods(List<CciActivityGoodsDTO> goodsRows) {
        if (goodsRows == null || goodsRows.isEmpty()) {
            return List.of();
        }
        List<Long> spuIds = goodsRows.stream().map(CciActivityGoodsDTO::getSpuId)
                .filter(Objects::nonNull).distinct().toList();
        // 商品中心 SPU: 编号/类目/标签/价格区间/建议零售价
        Map<Long, ApiSpuVO> spuMap = goodsApi.spuListByIds(spuIds).stream()
                .filter(spu -> spu.getId() != null)
                .collect(Collectors.toMap(ApiSpuVO::getId, Function.identity(), (a, b) -> a));
        // 商品中心 SKU 库存求和 (会订货等三方货盘 stock 为 null 不汇总)
        Map<Long, Integer> stockMap = goodsApi.skuListBySpuIds(spuIds).stream()
                .filter(sku -> sku.getSpuId() != null && sku.getStock() != null)
                .collect(Collectors.groupingBy(ApiSkuVO::getSpuId, Collectors.summingInt(ApiSkuVO::getStock)));
        // 行按渠道商分组富化 (channelId 必带, 同渠道一次 RPC), 缺铺货行剔除
        List<CciActivityGoodsDTO> keptRows = new ArrayList<>();
        goodsRows.stream()
                .collect(Collectors.groupingBy(CciActivityGoodsDTO::getChannelId, LinkedHashMap::new, Collectors.toList()))
                .forEach((channelId, channelRows) -> {
                    CciChannelGoodsQuery channelQuery = new CciChannelGoodsQuery();
                    channelQuery.setChannelId(channelId);
                    channelQuery.setSpuIdList(channelRows.stream()
                            .map(CciActivityGoodsDTO::getSpuId).filter(Objects::nonNull).distinct().toList());
                    channelQuery.setNonPaged(true);
                    Map<Long, StoreGoodsDetailRpcVO> voMap = storeGoodsApi.pageChannelSpuDetail(channelQuery).getRecords()
                            .stream()
                            .filter(vo -> vo.getSpuId() != null)
                            .collect(Collectors.toMap(StoreGoodsDetailRpcVO::getSpuId, Function.identity(), (a, b) -> a));
                    for (CciActivityGoodsDTO row : channelRows) {
                        StoreGoodsDetailRpcVO vo = voMap.get(row.getSpuId());
                        if (vo == null) {
                            log.info("CCI活动商品缺铺货行, 剔除: goodsRowId={}, spuId={}", row.getId(), row.getSpuId());
                            continue;
                        }
                        row.setGoodsName(vo.getSpuName());
                        row.setMainImg(vo.getSpuImg());
                        row.setSellPrice(vo.getSellPrice());
                        row.setSellNum(vo.getSellNum());
                        row.setSpuState(vo.getSpuState());
                        fillGoodsCenterInfo(row, spuMap.get(row.getSpuId()), stockMap.get(row.getSpuId()));
                        keptRows.add(row);
                    }
                });
        fillDisplayTags(keptRows);
        return keptRows;
    }

    /**
     * 按当前登录者身份批量回填商品展示标签
     *
     * <p>铺货剔除后仅对保留行发起, RPC 失败容错在端口实现内 (留空不击穿详情主链路);
     * 身份口径与商品中心列表一致 (C 端用户按会员)</p>
     *
     * @param keptRows 保留行, 原地回填 tags
     */
    private void fillDisplayTags(List<CciActivityGoodsDTO> keptRows) {
        List<Long> tagSpuIds = keptRows.stream().map(CciActivityGoodsDTO::getSpuId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, List<DisplayTagVO>> tagMap = goodsApi.tagsByIds(tagSpuIds, currentIdentityCode());
        keptRows.forEach(row -> row.setTags(tagMap.getOrDefault(row.getSpuId(), List.of())));
    }

    /**
     * 当前登录者身份编码 (商品标签可见性口径)
     *
     * <p>与商品中心列表同规则: C 端用户身份一律按会员; 无登录身份返回 null 由标签策略默认口径决定</p>
     *
     * @return 身份编码, 无登录身份返回 null
     */
    private Long currentIdentityCode() {
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        if (identity != null && SecurityUtils.getClientOrNull() == AccountEnum.Client.USER) {
            identity = AccountEnum.Identity.MEMBER;
        }
        return identity == null ? null : identity.getCode();
    }

    /**
     * 回填商品中心侧实时信息 (编号/类目/价格区间/建议零售价/总库存)
     *
     * @param row 活动商品行
     * @param spu 商品中心 SPU, 可空 (空则商品中心侧字段留空)
     * @param stock 总库存, 可空
     */
    private void fillGoodsCenterInfo(CciActivityGoodsDTO row, ApiSpuVO spu, Integer stock) {
        if (spu == null) {
            return;
        }
        row.setSpuCode(spu.getCode());
        row.setCategoryName(spu.getCategoryName());
        row.setSellPriceBegan(spu.getSalePriceBegan());
        row.setSellPriceEnd(spu.getSalePriceEnd());
        row.setSupplierPriceBegan(spu.getSupplierPriceBegan());
        row.setSupplierPriceEnd(spu.getSupplierPriceEnd());
        row.setUnitPrice(spu.getUnitPrice());
        row.setMarketPriceBegan(spu.getMarketPriceBegan());
        row.setMarketPriceEnd(spu.getMarketPriceEnd());
        row.setStockNum(stock);
    }

    @Override
    public Long create(CciActivitySaveReq req) {
        return cciActivityDomain.create(req);
    }

    @Override
    public void update(CciActivitySaveReq req) {
        cciActivityDomain.update(req);
    }

    @Override
    public void pause(Long id) {
        cciActivityDomain.pause(id);
    }

    @Override
    public void resume(Long id) {
        cciActivityDomain.resume(id);
    }

    @Override
    public void invalid(Long id) {
        cciActivityDomain.invalid(id);
    }

    @Override
    public Page<CciChannelGoodsDTO> channelGoods(CciChannelGoodsQuery query) {
        Page<CciChannelGoodsDTO> page = storeGoodsApi.pageChannelSelectedSpu(query);
        Set<Long> activitySpuIds = new HashSet<>(cciActivityDomain.validSpuIds(query.getActivityId()));
        page.getRecords().forEach(row -> row.setInActivity(activitySpuIds.contains(row.getSpuId())));
        return page;
    }
}
