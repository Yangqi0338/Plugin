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
import com.newzkl.platform.base.biz.store.facade.model.ChannelGoodsRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.ChannelSelectedSpuRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreGoodsIdsRpcQuery;
import com.newzkl.platform.base.biz.sys.domain.service.RegionDomain;
import com.newzkl.platform.base.biz.sys.model.region.vo.Area;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.*;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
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
    public Page<SelectedGoods> selectList(Long accountId, SelectListApiReq req) {
        ChannelSelectedSpuRpcQuery query = new ChannelSelectedSpuRpcQuery();
        query.setChannelId(accountId);
        query.setIdList(req.getSpuIdList());
        query.setName(req.getSpuName());
        query.setState(req.getSpuState());
        query.setCategoryId(req.getCategoryId());
        query.setMarketId(req.getMarketId());
        query.setState(StoreGoodsEnum.State.LISTED);
        query.reset(req);
        query.setSortField(CollUtil.map(req.getSortField(), sortField -> switch (sortField) {
            case "0" -> "2";
            case "1" -> "3";
            default -> sortField;
        }, true));
        Page<StoreGoodsDetailRpcVO> selectedPage = storeGoodsFacade.pageChannelSelectedSpu(query);
        Page<SelectedGoods> result = new Page<>(selectedPage.getCurrent(), selectedPage.getSize(), selectedPage.getTotal());
        List<StoreGoodsDetailRpcVO> rows = selectedPage.getRecords();
        if (rows.isEmpty()) {
            return result;
        }
        List<Long> spuIds = rows.stream().map(StoreGoodsDetailRpcVO::getSpuId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, SpuVO> spuById = loadSpus(spuIds).stream().collect(Collectors.toMap(SpuVO::getId, spu -> spu));
        Map<Long, SkuVO> skuById = loadSkus(spuIds, null).stream().collect(Collectors.toMap(SkuVO::getId, sku -> sku));
        Map<Long, List<StoreGoodsDetailRpcVO>> skuRowsByParent = loadSelectedSkus(accountId,
                rows.stream().map(StoreGoodsDetailRpcVO::getId).toList());
        result.setRecords(rows.stream()
                .filter(row -> row.getSpuId() != null && spuById.containsKey(row.getSpuId()))
                .map(row -> toSelectedGoods(row, spuById.get(row.getSpuId()),
                        skuRowsByParent.getOrDefault(row.getId(), List.of()), skuById))
                .toList());
        return result;
    }

    @Override
    public SelectedGoods selectDetail(Long accountId, Long id) {
        ThrowsException.isTrue(id == null, BaseErrorCode.PARAM, "选品 ID 不能为空");
        SelectListApiReq query = new SelectListApiReq();
        query.setSpuIdList(List.of(id));
        List<SelectedGoods> records = selectList(accountId, query).getRecords();
        ThrowsException.isTrue(records.isEmpty(), SpuErrorCode.NOT_EXIST_OR_STATE_ERROR);
        return records.getFirst();
    }

    @Override
    public List<ApiSpuVO> spuList(Long accountId, List<Long> spuIds) {
        return loadSpus(allowedSpuIds(accountId, spuIds)).stream().map(this::toApiSpu).toList();
    }

    @Override
    public List<ApiSkuVO> skuList(Long accountId, List<Long> spuIds, String itemCode) {
        return loadSkus(allowedSpuIds(accountId, spuIds), itemCode).stream().map(this::toApiSku).toList();
    }

    @Override
    public ApiSpuDetailVO spuDetail(Long accountId, Long spuId) {
        ThrowsException.isTrue(spuId == null, BaseErrorCode.PARAM, "SPU ID 不能为空");
        ThrowsException.isTrue(allowedSpuIds(accountId, List.of(spuId)).isEmpty(), SpuErrorCode.NOT_EXIST_OR_STATE_ERROR);
        SpuVO spu = spuService.spuVO(spuId, false);
        ThrowsException.isTrue(spu == null, SpuErrorCode.NOT_EXIST_OR_STATE_ERROR);
        ApiSpuDetailVO detail = new ApiSpuDetailVO();
        detail.setSpu(toApiSpu(spu));
        detail.setSkuList(TransferUtils.transfers(spu.getSkuList(), this::toApiSku));
        return detail;
    }

    @Override
    public List<ApiSpuStateVO> spuSaleState(Long accountId, List<Long> spuIds) {
        List<Long> allowed = allowedSpuIds(accountId, spuIds);
        if (allowed.isEmpty()) {
            return List.of();
        }
        SpuQuery query = new SpuQuery();
        query.setIdList(allowed);
        return spuRepository.spuList(query, SpuStateVO.class).stream().map(spu -> {
            ApiSpuStateVO state = new ApiSpuStateVO();
            state.setSpuId(spu.getId());
            state.setSaleState(toSaleState(spu.getState()));
            return state;
        }).toList();
    }

    private List<Long> allowedSpuIds(Long accountId, List<Long> spuIds) {
        if (accountId == null || CollUtil.isEmpty(spuIds)) {
            return List.of();
        }
        return storeGoodsFacade.queryChannelExistGoodsIds(ChannelGoodsRpcQuery.of(accountId, spuIds))
                .stream().distinct().toList();
    }

    private List<SpuVO> loadSpus(List<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        SpuQuery query = new SpuQuery();
        query.setIdList(ids);
        return spuDomain.listSelect(query);
    }

    private List<SkuVO> loadSkus(List<Long> spuIds, String itemCode) {
        if (spuIds.isEmpty()) {
            return List.of();
        }
        SkuQuery query = new SkuQuery();
        query.setSpuIdList(spuIds);
        query.setItemCode(itemCode);
        query.resetQueryList();
        return spuDomain.skuVOList(query);
    }

    private Map<Long, List<StoreGoodsDetailRpcVO>> loadSelectedSkus(Long accountId, List<Long> ids) {
        return storeGoodsFacade.listSkuBySelectedSpuIds(StoreGoodsIdsRpcQuery.of(accountId, ids)).stream()
                .collect(Collectors.groupingBy(StoreGoodsDetailRpcVO::getGoodsId));
    }

    @Override
    public List<ApiCategoryVO> categoryList(Long accountId, Long pid) {
        SpuCategoryQuery query = new SpuCategoryQuery();
        // 平台公共分类归属 0，渠道私有分类仅返回当前签名账号的数据。
        ThrowsException.isNull(accountId, BaseErrorCode.NO_AUTH, "分类查询缺少渠道账号");
//        query.setAccountIdList(accountId == 0L ? List.of(0L) : List.of(0L, accountId));
        query.setPid(pid != null && pid == 0L ? null : pid);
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
        brand.setCategoryIdList(dto.getCategoryIdList());
        brand.setState(CommonEnum.YesOrNo.YES.getCode()); // 平台品牌默认启用
        return brand;
    }

    private ApiSpuVO toApiSpu(SpuVO source) {
        ApiSpuVO spu = TransferUtils.transfer(source, ApiSpuVO.class);
        spu.setSaleState(toSaleState(source.getState()));
        spu.setSaleAttributeList(TransferUtils.transfers(source.getSpuSaleAttributeList(), ApiSpuAttributeVO.class));
        spu.setParamAttributeList(TransferUtils.transfers(source.getSpuParamAttributeList(), ApiSpuAttributeVO.class));
        if (source.getExpand() != null) {
            spu.setCategoryName(source.getExpand().getCategoryName());
            spu.setBrandName(source.getExpand().getBrandName());
            spu.setSupplierPriceBegan(source.getExpand().getSupplierPriceBegan());
            spu.setSupplierPriceEnd(source.getExpand().getSupplierPriceEnd());
            spu.setSalePriceBegan(source.getExpand().getSalePriceBegan());
            spu.setSalePriceEnd(source.getExpand().getSalePriceEnd());
        }
        return spu;
    }

    private ApiSkuVO toApiSku(SkuVO source) {
        ApiSkuVO sku = TransferUtils.transfer(source, ApiSkuVO.class);
        sku.setSaleAttribute(TransferUtils.transfers(source.getSaleAttribute(), ApiSkuSaleAttributeVO.class));
        if (source.getExpand() != null) {
            sku.setSalesStatus(source.getExpand().getSalesStatus());
        }
        return sku;
    }

    private SelectedGoods toSelectedGoods(StoreGoodsDetailRpcVO row, SpuVO source,
                                         List<StoreGoodsDetailRpcVO> skuRows, Map<Long, SkuVO> skuById) {
        ApiSpuVO spu = toApiSpu(source);
        spu.setId(row.getId());
        spu.setOutSpuId(null);
        spu.setSellNum(row.getSellNum());
        if (row.getState() != null) {
            boolean listed = row.getState() == StoreGoodsEnum.State.LISTED;
            spu.setSaleState(CommonEnum.YesOrNo.getByBool(listed));
            spu.setState(listed ? SpuEnum.State.SALE : SpuEnum.State.DOWN);
        }
        if (!Money.isNull(row.getUnitPrice())) {
            spu.setUnitPrice(row.getUnitPrice());
        }
        if (!Money.isNull(row.getSupplierPrice())) {
            spu.setSupplierPriceBegan(row.getSupplierPrice());
        }
        if (!Money.isNull(row.getSellPrice())) {
            spu.setSalePrice(row.getSellPrice());
        }
        ApiSpuDetailVO detail = new ApiSpuDetailVO();
        detail.setSpu(spu);
        detail.setSkuList(skuRows.stream()
                .filter(skuRow -> {
                    SkuVO sku = skuRow.getSkuId() == null ? null : skuById.get(skuRow.getSkuId());
                    return sku != null && Objects.equals(source.getId(), sku.getSpuId());
                })
                .map(skuRow -> toSelectedSku(skuRow, skuById.get(skuRow.getSkuId())))
                .toList());
        return new SelectedGoods(source.getId(), detail);
    }

    private ApiSkuVO toSelectedSku(StoreGoodsDetailRpcVO row, SkuVO source) {
        ApiSkuVO sku = toApiSku(source);
        sku.setId(row.getId());
        sku.setSpuId(row.getGoodsId());
        sku.setOutSkuId(null);
        if (row.getState() != null) {
            sku.setSalesStatus(row.getState() == StoreGoodsEnum.State.LISTED
                    ? PalletGoodsEnum.OutState.ON_SHELF : PalletGoodsEnum.OutState.OFF_SHELF);
        }
        if (!Money.isNull(row.getSellPrice())) {
            sku.setSalePrice(row.getSellPrice());
        }
        if (!Money.isNull(row.getSupplierPrice())) {
            sku.setSupplyPrice(row.getSupplierPrice());
        }
        if (!Money.isNull(row.getUnitPrice())) {
            sku.setUnitPrice(row.getUnitPrice());
        }
        return sku;
    }
}
