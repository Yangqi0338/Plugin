package com.newzkl.platform.plugin.openapi.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.application.goods.service.spu.SpuCategoryService;
import com.newzkl.platform.base.biz.goods.application.goods.service.spu.SpuService;
import com.newzkl.platform.base.biz.goods.domain.brand.service.BrandDomain;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.entity.BrandDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.goods.model.goods.query.brand.BrandQuery;
import com.newzkl.platform.base.biz.goods.model.goods.query.spu.SpuCategoryQuery;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.SpuCategoryVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuStateVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletAreaAddress;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletBrand;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletChannelType;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.ChannelSelectedSpuRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreGoodsIdsRpcQuery;
import com.newzkl.platform.base.biz.sys.domain.service.RegionDomain;
import com.newzkl.platform.base.biz.sys.model.region.vo.Area;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.*;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.plugin.openapi.domain.adapt.api.GoodsApi;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 商品跨域出站端口实现
 *
 * <p>照 biz-order {@code OrderApiImpl} 范式: 已迁能力真调 Base biz-goods
 * {@code SpuService}/{@code SpuCategoryService} 与 biz-market
 * {@code GoodsRelationDomain}/{@code MarketDomain}。biz-market 无 application/facade
 * 层, 直注 domain service。</p>
 *
 * @author KC
 */
@Component("openApiGoodsApi")
@RequiredArgsConstructor
public class GoodsApiImpl implements GoodsApi {

    private final SpuService spuService;
    private final SpuDomain spuDomain;
    private final SpuRepository spuRepository;
    private final SpuCategoryService spuCategoryService;
    private final MarketDomain marketDomain;
    private final StoreGoodsFacade storeGoodsFacade;
    private final BrandDomain brandDomain;
    private final RegionDomain regionDomain;

    @Override
    public Page<ApiChannelSpuRelationVO> selectList(Long accountId, SelectListApiReq req) {
        ChannelSelectedSpuRpcQuery query = new ChannelSelectedSpuRpcQuery();
        query.setChannelId(accountId);
        // 实际上是门店商品id
        query.setIdList(req.getSpuIdList());
        query.setName(req.getSpuName());
        query.setState(req.getSpuState());
        query.setCategoryId(req.getCategoryId());
        query.setMarketId(req.getMarketId());
        req.setSortField(CollUtil.map(req.getSortField(), (sortField) ->
                switch (sortField) {
                    case "0" -> "2";
                    case "1" -> "3";
                    default -> sortField;
                }
                , true));
        query.reset(req);
        Page<StoreGoodsDetailRpcVO> page = storeGoodsFacade.pageChannelSelectedSpu(query);
        return TransferUtils.transferPage(page, this::toApiChannelSpuRelationVO);
    }

    @Override
    public List<ApiSpuVO> spuList(Long accountId, List<Long> selectedGoodsIdList) {
        // selectedGoodsIdList 实际是选品id（store_goods.id），先查选品数据
        StoreGoodsIdsRpcQuery storeQuery = new StoreGoodsIdsRpcQuery();
        storeQuery.setIdList(selectedGoodsIdList);
        List<StoreGoodsDetailRpcVO> selectedList = storeGoodsFacade.listByIdList(storeQuery);

        if (CollUtil.isEmpty(selectedList)) {
            return List.of();
        }

        // 提取真实 spuId 列表
        List<Long> realSpuIds = selectedList.stream()
                .map(StoreGoodsDetailRpcVO::getSpuId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        // 查询 SPU 数据作为补充
        Map<Long, SpuVO> spuMap = Map.of();
        if (CollUtil.isNotEmpty(realSpuIds)) {
            SpuQuery spuQuery = new SpuQuery();
            spuQuery.setIdList(realSpuIds);
            List<SpuVO> spuVOList = spuDomain.listSelect(spuQuery);
            spuMap = spuVOList.stream().collect(Collectors.toMap(SpuVO::getId, v -> v));
        }

        // 优先使用选品数据，缺失字段从 SPU 补充
        Map<Long, SpuVO> finalSpuMap = spuMap;
        return selectedList.stream()
                .map(selected -> toApiSpuVOFromSelected(selected, finalSpuMap.get(selected.getSpuId())))
                .toList();
    }

    @Override
    public List<ApiSkuVO> skuList(Long accountId, List<Long> selectedGoodsIdList, String itemCode) {
        // selectedGoodsIdList 实际是选品id（store_goods.id），先查选品数据
        StoreGoodsIdsRpcQuery storeQuery = new StoreGoodsIdsRpcQuery();
        storeQuery.setIdList(selectedGoodsIdList);
        List<StoreGoodsDetailRpcVO> selectedList = storeGoodsFacade.listByIdList(storeQuery);

        if (CollUtil.isEmpty(selectedList)) {
            return List.of();
        }

        // 提取真实 spuId 列表
        List<Long> realSpuIds = selectedList.stream()
                .map(StoreGoodsDetailRpcVO::getSpuId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        // 查询 SKU 数据作为补充
        Map<Long, List<SkuVO>> skuMapBySpuId = Map.of();
        if (CollUtil.isNotEmpty(realSpuIds)) {
            SkuQuery skuQuery = new SkuQuery();
            skuQuery.setSpuIdList(realSpuIds);
            skuQuery.setItemCode(itemCode);
            List<SkuVO> skuVOList = spuDomain.skuVOList(skuQuery);
            skuMapBySpuId = skuVOList.stream().collect(Collectors.groupingBy(SkuVO::getSpuId));
        }

        // 按 SPU 返回其下所有 SKU（优先使用选品数据，缺失字段从 SKU 补充）
        Map<Long, List<SkuVO>> finalSkuMap = skuMapBySpuId;
        return selectedList.stream()
                .flatMap(selected -> {
                    List<SkuVO> skus = finalSkuMap.getOrDefault(selected.getSpuId(), List.of());
                    return skus.stream().map(sku -> toApiSkuVOFromSelected(selected, sku));
                })
                .toList();
    }

    @Override
    public ApiSpuDetailVO spuDetail(Long accountId, Long selectedGoodsId) {
        // selectedGoodsId 实际是选品id（store_goods.id），先查选品数据
        StoreGoodsIdsRpcQuery storeQuery = new StoreGoodsIdsRpcQuery();
        storeQuery.setIdList(List.of(selectedGoodsId));
        List<StoreGoodsDetailRpcVO> selectedList = storeGoodsFacade.listByIdList(storeQuery);

        if (CollUtil.isEmpty(selectedList)) {
            return new ApiSpuDetailVO();
        }

        StoreGoodsDetailRpcVO selected = selectedList.get(0);
        Long realSpuId = selected.getSpuId();

        // 查询 SPU 详情作为补充
        SpuVO spuVO = spuService.spuVO(realSpuId, false);

        ApiSpuDetailVO apiSpuDetailVO = new ApiSpuDetailVO();
        apiSpuDetailVO.setSpu(toApiSpuVOFromSelected(selected, spuVO));

        // SKU 列表也要结合选品数据
        List<ApiSkuVO> skuList = spuVO.getSkuList().stream()
                .map(sku -> toApiSkuVOFromSelected(selected, sku))
                .toList();
        apiSpuDetailVO.setSkuList(skuList);

        return apiSpuDetailVO;
    }

    @Override
    public List<ApiSpuStateVO> spuSaleState(Long accountId, List<Long> selectedGoodsIdList) {
        // selectedGoodsIdList 实际是选品id（store_goods.id），先查选品数据
        StoreGoodsIdsRpcQuery storeQuery = new StoreGoodsIdsRpcQuery();
        storeQuery.setIdList(selectedGoodsIdList);
        List<StoreGoodsDetailRpcVO> selectedList = storeGoodsFacade.listByIdList(storeQuery);

        if (CollUtil.isEmpty(selectedList)) {
            return List.of();
        }

        // 优先使用选品的 spuState，如果选品没有状态则查 SPU 补充
        return selectedList.stream()
                .map(selected -> {
                    ApiSpuStateVO apiSpuStateVO = new ApiSpuStateVO();
                    apiSpuStateVO.setSpuId(selected.getSpuId());

                    // 优先用选品的 spuState
                    if (selected.getSpuState() != null) {
                        apiSpuStateVO.setSaleState(toSaleState(selected.getSpuState()));
                    } else {
                        // 降级查 SPU 状态
                        SpuQuery spuQuery = new SpuQuery();
                        spuQuery.setIdList(List.of(selected.getSpuId()));
                        List<SpuStateVO> spuStateVOList = spuRepository.spuList(spuQuery, SpuStateVO.class);
                        if (CollUtil.isNotEmpty(spuStateVOList)) {
                            apiSpuStateVO.setSaleState(toSaleState(spuStateVOList.get(0).getState()));
                        }
                    }
                    return apiSpuStateVO;
                })
                .toList();
    }

    @Override
    public List<ApiCategoryVO> categoryList(Long accountId, Long pid) {
        SpuCategoryQuery query = new SpuCategoryQuery();
        query.setAccountId(accountId);
        query.setPid(pid);
        List<SpuCategoryVO> list = spuCategoryService.categoryList(query);
        return TransferUtils.transfers(list, ApiCategoryVO.class);
    }


    @Override
    public List<MarketRpcVO> queryAccountBindMarket(Long accountId) {
        return marketDomain.queryAccountBindMarket(accountId);
    }

    @Override
    public List<PalletBrand> brandList(Long accountId, int page, int limit) {
        BrandQuery query = new BrandQuery();
        query.setPageNo(page);
        query.setPageSize(limit);
        Page<BrandDTO> brandPage = brandDomain.brandPage(query);
        if (brandPage == null || CollUtil.isEmpty(brandPage.getRecords())) {
            return List.of();
        }
        return brandPage.getRecords().stream()
                .map(this::toPalletBrand)
                .collect(java.util.stream.Collectors.toList());
    }

    @Override
    public List<PalletBrand> brands(Long accountId, List<String> brandIds) {
        if (CollUtil.isEmpty(brandIds)) {
            return List.of();
        }
        return brandIds.stream()
                .map(id -> {
                    try {
                        return brandDomain.brandById(Long.parseLong(id));
                    } catch (Exception e) {
                        return null;
                    }
                })
                .filter(java.util.Objects::nonNull)
                .map(this::toPalletBrand)
                .collect(java.util.stream.Collectors.toList());
    }

    @Override
    public List<PalletChannelType> channelTypeList(Long accountId) {
        return java.util.Arrays.stream(com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum.ChannelType.values())
                .map(ct -> new PalletChannelType(String.valueOf(ct.getCode()), ct.getValue(), 1))
                .collect(java.util.stream.Collectors.toList());
    }

    @Override
    public List<PalletAreaAddress> areaList(Long accountId) {
        List<Area> areaList = regionDomain.getRegionList(null, true);
        if (CollUtil.isEmpty(areaList)) {
            return List.of();
        }
        return areaList.stream()
                .map(area -> new PalletAreaAddress(
                        area.getCode() != null ? String.valueOf(area.getCode()) : null,
                        area.getName(),
                        area.getPid() != null ? String.valueOf(area.getPid()) : null,
                        area.getLevel()
                ))
                .collect(java.util.stream.Collectors.toList());
    }

    @Override
    public Page<ApiSpuDetailVO> storeGoodsList(Long accountId, SelectListApiReq req) {
        // 1. 查询 store_goods 分页
        ChannelSelectedSpuRpcQuery storeQuery = new ChannelSelectedSpuRpcQuery();
        storeQuery.setChannelId(accountId);
        storeQuery.setSpuIdList(req.getSpuIdList());
        storeQuery.setName(req.getSpuName());
        if (req.getSpuState() != null) {
            storeQuery.setState(req.getSpuState());
        }
        storeQuery.setPageNo(req.getPageNo());
        storeQuery.setPageSize(req.getPageSize());

        Page<StoreGoodsDetailRpcVO> storeGoodsPage = storeGoodsFacade.pageChannelSelectedSpu(storeQuery);

        if (CollUtil.isEmpty(storeGoodsPage.getRecords())) {
            return new Page<>(req.getPageNo(), req.getPageSize());
        }

        // 2. 提取真实 spuId 列表
        List<Long> realSpuIds = storeGoodsPage.getRecords().stream()
                .map(StoreGoodsDetailRpcVO::getSpuId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        // 3. 批量查询 SPU 详情
        Map<Long, SpuVO> spuMap = Map.of();
        if (CollUtil.isNotEmpty(realSpuIds)) {
            SpuQuery spuQuery = new SpuQuery();
            spuQuery.resetQueryList();
            spuQuery.setIdList(realSpuIds);
            List<SpuVO> spuVOList = spuDomain.querySpuPage(spuQuery).getRecords();
            spuMap = spuVOList.stream().collect(Collectors.toMap(SpuVO::getId, v -> v));
        }

        // 4. 组装 ApiSpuDetailVO（每个 store_goods 对应一个完整商品）
        Map<Long, SpuVO> finalSpuMap = spuMap;
        List<ApiSpuDetailVO> detailList = storeGoodsPage.getRecords().stream()
                .map(selected -> {
                    ApiSpuDetailVO detail = new ApiSpuDetailVO();

                    SpuVO spuVO = finalSpuMap.get(selected.getSpuId());
                    if (spuVO == null || CollUtil.isEmpty(spuVO.getSkuList())) {
                        return null;
                    }

                    // 组装 SPU
                    detail.setSpu(toApiSpuVOFromSelected(selected, spuVO));

                    // 组装 SKU 列表
                    List<ApiSkuVO> skuList = spuVO.getSkuList().stream()
                            .map(sku -> toApiSkuVOFromSelected(selected, sku))
                            .toList();
                    detail.setSkuList(skuList);

                    return detail;
                })
                .filter(Objects::nonNull)
                .toList();

        // 5. 构建分页结果
        Page<ApiSpuDetailVO> result = new Page<>(req.getPageNo(), req.getPageSize());
        result.setRecords(detailList);
        result.setTotal(storeGoodsPage.getTotal());

        return result;
    }

    /**
     * SPU 状态映射为对外售卖状态
     */
    private CommonEnum.YesOrNo toSaleState(SpuEnum.State state) {
        return SpuEnum.State.SALE == state
                ? CommonEnum.YesOrNo.YES
                : CommonEnum.YesOrNo.NO;
    }

    /**
     * BrandDTO → PalletBrand
     */
    private PalletBrand toPalletBrand(BrandDTO dto) {
        PalletBrand brand = new PalletBrand();
        brand.setBrandId(dto.getId() != null ? String.valueOf(dto.getId()) : null);
        brand.setBrandName(dto.getName());
        brand.setLogo(dto.getLogo());
        brand.setState(CommonEnum.YesOrNo.YES.getCode()); // 平台品牌默认启用
        return brand;
    }

    /**
     * SPU 视图对象转对外 API 视图对象（从选品数据优先）
     *
     * @param selected 选品数据（优先）
     * @param spuVO    SPU 视图对象（补充）
     * @return 对外 SPU 视图对象
     */
    private ApiSpuVO toApiSpuVOFromSelected(StoreGoodsDetailRpcVO selected, SpuVO spuVO) {
        ApiSpuVO apiSpuVO = new ApiSpuVO();

        // 优先使用选品数据
        if (selected != null) {
            apiSpuVO.setId(selected.getSpuId());
            apiSpuVO.setCode(selected.getSpuCode());
            apiSpuVO.setName(selected.getSpuName());
            apiSpuVO.setImg(selected.getSpuImg());
            apiSpuVO.setAccountId(selected.getSupplierId());
            apiSpuVO.setFreightTemplateId(selected.getFreightTemplateId());
            apiSpuVO.setChannelType(selected.getChannelType());

            // 价格字段优先用选品的
            if (selected.getUnitPrice() != null) {
                apiSpuVO.setUnitPrice(selected.getUnitPrice());
            }
            if (selected.getSupplierPrice() != null) {
                apiSpuVO.setSupplierPriceBegan(selected.getSupplierPrice());
            }
            if (selected.getSpuSupplyPrice() != null && apiSpuVO.getSupplierPriceBegan() == null) {
                apiSpuVO.setSupplierPriceBegan(selected.getSpuSupplyPrice());
            }

            // 状态优先用选品的 spuState
            if (selected.getSpuState() != null) {
                apiSpuVO.setSaleState(toSaleState(selected.getSpuState()));
            }
        }

        // 缺失字段从 SPU 补充
        if (spuVO != null) {
            if (apiSpuVO.getId() == null) apiSpuVO.setId(spuVO.getId());
            if (apiSpuVO.getCode() == null) apiSpuVO.setCode(spuVO.getCode());
            if (apiSpuVO.getName() == null) apiSpuVO.setName(spuVO.getName());
            if (apiSpuVO.getImg() == null) apiSpuVO.setImg(spuVO.getImg());
            if (apiSpuVO.getAccountId() == null) apiSpuVO.setAccountId(spuVO.getAccountId());
            if (apiSpuVO.getFreightTemplateId() == null) apiSpuVO.setFreightTemplateId(spuVO.getFreightTemplateId());
            if (apiSpuVO.getChannelType() == null) apiSpuVO.setChannelType(spuVO.getChannelType());
            if (apiSpuVO.getUnitPrice() == null) apiSpuVO.setUnitPrice(spuVO.getUnitPrice());
            if (apiSpuVO.getSupplierPriceBegan() == null && spuVO.getExpand() != null) {
                apiSpuVO.setSupplierPriceBegan(spuVO.getExpand().getSupplierPriceBegan());
            }
            if (apiSpuVO.getSaleState() == null) {
                apiSpuVO.setSaleState(toSaleState(spuVO.getState()));
            }

            // 属性列表只能从 SPU 取
            apiSpuVO.setSaleAttributeList(TransferUtils.transfers(spuVO.getSpuSaleAttributeList(), ApiSpuAttributeVO.class));
            apiSpuVO.setParamAttributeList(TransferUtils.transfers(spuVO.getSpuParamAttributeList(), ApiSpuAttributeVO.class));
        }

        return apiSpuVO;
    }

    /**
     * SKU 视图对象转对外 API 视图对象（从选品数据优先）
     *
     * @param selected 选品数据（优先）
     * @param skuVO    SKU 视图对象（补充）
     * @return 对外 SKU 视图对象
     */
    private ApiSkuVO toApiSkuVOFromSelected(StoreGoodsDetailRpcVO selected, SkuVO skuVO) {
        ApiSkuVO apiSkuVO = new ApiSkuVO();

        // 优先使用选品数据（选品是 SPU 级，部分 SKU 字段仍需从 skuVO 取）
        if (selected != null) {
            // 价格优先用选品的
            if (selected.getSellPrice() != null) {
                apiSkuVO.setSalePrice(selected.getSellPrice());
            }
            if (selected.getSupplierPrice() != null) {
                apiSkuVO.setSupplyPrice(selected.getSupplierPrice());
            }
            if (selected.getUnitPrice() != null) {
                apiSkuVO.setUnitPrice(selected.getUnitPrice());
            }
        }

        // SKU 基本信息从 skuVO 取
        if (skuVO != null) {
            apiSkuVO.setId(skuVO.getId());
            apiSkuVO.setSpuId(skuVO.getSpuId());
            apiSkuVO.setName(skuVO.getName());
            apiSkuVO.setImg(skuVO.getImg());
            apiSkuVO.setOutSkuId(skuVO.getOutSkuId());
            apiSkuVO.setItemCode(skuVO.getItemCode());
            apiSkuVO.setBuyStartQty(skuVO.getBuyStartQty());

            // 价格字段：选品没有则用 SKU 的
            if (apiSkuVO.getSalePrice() == null) apiSkuVO.setSalePrice(skuVO.getSalePrice());
            if (apiSkuVO.getSupplyPrice() == null) apiSkuVO.setSupplyPrice(skuVO.getSupplyPrice());
            if (apiSkuVO.getUnitPrice() == null) apiSkuVO.setUnitPrice(skuVO.getUnitPrice());

            // 销售属性只能从 SKU 取
            apiSkuVO.setSaleAttribute(TransferUtils.transfers(skuVO.getSaleAttribute(), ApiSkuSaleAttributeVO.class));
        }

        return apiSkuVO;
    }

    /**
     * 铺货 SPU 行转开放平台选品出参
     *
     * @param row 铺货 SPU 行
     * @return 对外选品视图
     */
    private ApiChannelSpuRelationVO toApiChannelSpuRelationVO(StoreGoodsDetailRpcVO row) {
        ApiChannelSpuRelationVO vo = new ApiChannelSpuRelationVO();
        vo.setSpuId(row.getId());
        vo.setPlatformSpuId(row.getSpuId());
        vo.setName(row.getSpuName());
        vo.setImg(row.getSpuImg());
        vo.setSpuState(row.getState());
        vo.setUnitPrice(row.getUnitPrice());
        return vo;
    }
}
