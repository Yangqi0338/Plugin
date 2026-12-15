package com.newzkl.platform.plugin.scm.spi;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.spi.ThirdPartyGoodsStrategy;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartyGoodsSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartySkuChannelSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartySkuSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuSaleAttributeVO;
import com.newzkl.platform.base.biz.goods.model.pallet.*;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.ApiCategoryVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.ThirdPartyGoodsResult;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import com.newzkl.platform.plugin.openapi.action.cmd.GoodsCmd;
import com.newzkl.platform.plugin.openapi.platform.model.SpuSelectReq;
import com.newzkl.platform.plugin.scm.config.PlatformApiConfig;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import com.newzkl.platform.plugin.scm.service.PalletGoodsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * SCM 以 P 为直接上游，通知仅用于触发回查，不将增量报文当完整 SKU 快照。
 */
@Slf4j
@Component
public class PlatformGoodsStrategy implements ThirdPartyGoodsStrategy {

    @Autowired
    private SpuDomain spuDomain;

    @Autowired
    private PalletGoodsService palletGoodsService;

    @Override
    public Page<ApiSpuDetailVO> palletSpuPage(PalletSpuQuery query) {
        return palletGoodsService.palletSpuPage(query);
    }

    @Override
    public ApiSpuDetailVO palletSpu(PalletSpuQuery query) {
        return palletGoodsService.palletSpu(query);
    }

    @Override
    public List<ApiCategoryVO> palletCategoryList(PalletCategoryQuery query) {
        return TransferUtils.transfers(getCategoryList(), ApiCategoryVO.class);
    }

    @Override
    public void selectProduct(String outSpuId) {
        ThrowsException.isTrue(StrUtil.isBlank(outSpuId), BaseErrorCode.PARAM, "外部商品 ID 不能为空");
        SpuSelectReq request = new SpuSelectReq();
        request.setSpuIdList(List.of(outSpuId));
        ThrowsException.isTrue(!Boolean.TRUE.equals(platformGateway.selectSupplierSpus(request)),
                BaseErrorCode.CUSTOM, "乐态选品失败");
    }

    @Override
    public boolean supports(Object type) {
        return PlatformTypeEnum.LE_TAI == type;
    }

    @Override
    public ThirdPartyGoodsResult sync(PlatformTypeEnum platformType, String outSpuId, String itemJson) {
        ThrowsException.isTrue(!supports(platformType) || StrUtil.isBlank(outSpuId),
                SpuErrorCode.THIRD_PARTY_REFRESH_UNAVAILABLE);
        ThirdPartyGoodsSnapshotDTO snapshot = getProductById(outSpuId);
        ThrowsException.isTrue(snapshot == null || !outSpuId.equals(snapshot.getOutSpuId())
                        || CollUtil.isEmpty(snapshot.getSkuList()), SpuErrorCode.THIRD_PARTY_DATA_UNAVAILABLE);
        spuDomain.syncThirdPartyGoods(snapshot);
        return new PlatformGoodsResult(outSpuId, itemJson);
    }

    private record PlatformGoodsResult(String outSpuId, String request) implements ThirdPartyGoodsResult {
        @Override
        public String getOutSpuId() {
            return outSpuId;
        }

        @Override
        public String getGoodsReq() {
            return request;
        }

        @Override
        public String getGoodsRes() {
            return "{\"snapshotRead\":true}";
        }
    }

    @Autowired
    private PlatformGateway platformGateway;

    @Autowired
    private PlatformApiConfig apiConfig;

    @Override
    public ThirdPartyGoodsSnapshotDTO getProductById(String productId) {
        try {
            ApiSpuDetailVO spuDetail = platformGateway.getSpuDetail(Long.valueOf(productId));
            if (spuDetail == null || spuDetail.getSpu() == null) {
                return null;
            }
            return toSnapshot(spuDetail);
        } catch (Exception e) {
            log.error("查询平台商品失败，productId={}", productId, e);
            return null;
        }
    }

    @Override
    public List<PalletCategory> getCategoryList() {
        try {
            GoodsCmd.CategoryListReq req = new GoodsCmd.CategoryListReq();
            req.setPid(0L);
            List<ApiCategoryVO> list = platformGateway.getCategoryList(req);
            if (CollUtil.isEmpty(list)) {
                return new ArrayList<>();
            }
            return TransferUtils.transfers(list, PalletCategory.class);
        } catch (Exception e) {
            log.error("查询平台类目列表失败", e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<PalletBrand> getBrandList(int page, int limit) {
        try {
            GoodsCmd.BrandListReq req = new GoodsCmd.BrandListReq();
            req.setPageNo(page);
            req.setLimit(limit);
            return platformGateway.getBrandList(req);
        } catch (Exception e) {
            log.error("查询平台品牌列表失败，page={}, limit={}", page, limit, e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<PalletBrand> getBrands(List<String> brandIds) {
        try {
            GoodsCmd.BrandIdsReq req = new GoodsCmd.BrandIdsReq();
            req.setBrandIds(brandIds);
            return platformGateway.getBrands(req);
        } catch (Exception e) {
            log.error("批量查询平台品牌失败，brandIds={}", brandIds, e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<PalletChannelType> getChannelTypeList() {
        try {
            return platformGateway.getChannelTypeList();
        } catch (Exception e) {
            log.error("查询平台渠道类型列表失败", e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<PalletAreaAddress> getAreaAddressList() {
        try {
            return platformGateway.getAreaAddressList();
        } catch (Exception e) {
            log.error("查询平台地区列表失败", e);
            return new ArrayList<>();
        }
    }

    private ThirdPartyGoodsSnapshotDTO toSnapshot(ApiSpuDetailVO spuDetail) {
        ApiSpuVO spu = spuDetail.getSpu();
        ThirdPartyGoodsSnapshotDTO snapshot = new ThirdPartyGoodsSnapshotDTO();
        snapshot.setOutSpuId(String.valueOf(spu.getId()));
        snapshot.setPlatformType(PlatformTypeEnum.LE_TAI);
        snapshot.setOutState(toOutState(spu.getSaleState()));
        snapshot.setIsDelete(CommonEnum.YesOrNo.NO);
        snapshot.setName(spu.getName());
        snapshot.setOriginalName(spu.getTitle());
        snapshot.setImageList(parseImages(spu.getScrollImg()));
        snapshot.setRichDesc(buildRichDesc(spu.getDetail()));
        snapshot.setSellingPoints(parseSellingPoints(spu));
        snapshot.setSkuList(toSkuSnapshotList(spuDetail.getSkuList()));
        return snapshot;
    }

    private List<ThirdPartySkuSnapshotDTO> toSkuSnapshotList(List<ApiSkuVO> skuList) {
        if (CollUtil.isEmpty(skuList)) {
            return List.of();
        }
        List<ThirdPartySkuSnapshotDTO> result = new ArrayList<>(skuList.size());
        for (ApiSkuVO sku : skuList) {
            if (sku == null || sku.getId() == null) {
                continue;
            }
            ThirdPartySkuSnapshotDTO skuSnapshot = new ThirdPartySkuSnapshotDTO();
            skuSnapshot.setOutSkuId(String.valueOf(sku.getId()));
            skuSnapshot.setImg(sku.getImg());
            skuSnapshot.setSaleAttributes(toSaleAttributes(sku));
            skuSnapshot.setUnit("件");
            skuSnapshot.setBuyStartQty(sku.getBuyStartQty());
            skuSnapshot.setChannels(toChannelSnapshotList(sku));
            result.add(skuSnapshot);
        }
        return result;
    }

    private List<SkuSaleAttributeVO> toSaleAttributes(ApiSkuVO sku) {
        if (CollUtil.isEmpty(sku.getSaleAttribute())) {
            return List.of();
        }
        return sku.getSaleAttribute().stream()
                .map(attr -> {
                    SkuSaleAttributeVO a = new SkuSaleAttributeVO();
                    a.setName(attr.getName());
                    a.setValue(attr.getValue());
                    return a;
                })
                .collect(Collectors.toList());
    }

    private List<ThirdPartySkuChannelSnapshotDTO> toChannelSnapshotList(ApiSkuVO sku) {
        ThirdPartySkuChannelSnapshotDTO channel = new ThirdPartySkuChannelSnapshotDTO();
        channel.setChannelType(apiConfig.getChannelType());
        channel.setSupplyPrice(sku.getSupplyPrice());
        channel.setMarketPrice(sku.getMarketPrice());
        channel.setSalesStatus(sku.getSalesStatus() != null
                ? sku.getSalesStatus()
                : PalletGoodsEnum.OutState.ON_SHELF);
        channel.setItemCode(sku.getBarCode());
        channel.setMinBuyNum(sku.getBuyStartQty());
        return List.of(channel);
    }

    private List<String> parseImages(String scrollImg) {
        if (StrUtil.isBlank(scrollImg)) {
            return List.of();
        }
        return Arrays.stream(scrollImg.split(","))
                .filter(StrUtil::isNotBlank)
                .map(String::trim)
                .collect(Collectors.toList());
    }

    private String buildRichDesc(String detail) {
        if (StrUtil.isBlank(detail)) {
            return "";
        }
        return Arrays.stream(detail.split(","))
                .filter(StrUtil::isNotBlank)
                .map(String::trim)
                .map(img -> "<img src=\"" + img + "\" />")
                .collect(Collectors.joining());
    }

    private List<String> parseSellingPoints(ApiSpuVO spu) {
        List<String> points = new ArrayList<>();
        if (StrUtil.isNotBlank(spu.getBrandName())) {
            points.add(spu.getBrandName());
        }
        if (StrUtil.isNotBlank(spu.getCategoryName())) {
            points.add(spu.getCategoryName());
        }
        return points;
    }

    /**
     * ApiSpuVO.saleState (YES=上架) → PalletGoodsEnum.OutState (ON_SHELF=1, OFF_SHELF=0)
     */
    private PalletGoodsEnum.OutState toOutState(CommonEnum.YesOrNo saleState) {
        if (saleState == null) {
            return null;
        }
        return PalletGoodsEnum.OutState.getByLogicGate(saleState);
    }
}
