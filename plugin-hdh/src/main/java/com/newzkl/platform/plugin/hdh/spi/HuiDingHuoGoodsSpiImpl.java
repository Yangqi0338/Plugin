package com.newzkl.platform.plugin.hdh.spi;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.goods.domain.spi.GoodsPalletSpi;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartyGoodsSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.pallet.*;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.hdh.model.Item;
import com.newzkl.platform.plugin.hdh.model.req.*;
import com.newzkl.platform.plugin.hdh.model.res.*;
import com.newzkl.platform.plugin.hdh.utils.HuiDingHuoGoodsSnapshotConverter;
import com.newzkl.platform.plugin.hdh.utils.HuiDingHuoGoodsUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 会订货商品 SPI 实现
 *
 * <p>使用 @ConditionalOnMissingBean 确保与 plugin-scm 的实现互斥。
 * 优先使用会订货实现（通过 bean name 排序，hdh 字母序在 platform 前）。</p>
 *
 * @author KC
 */
@Slf4j
@Component
@ConditionalOnMissingBean(name = "platformGoodsSpiImpl")
public class HuiDingHuoGoodsSpiImpl implements GoodsPalletSpi {

    @Override
    public ThirdPartyGoodsSnapshotDTO getProductById(String productId) {
        try {
            HuiDingHuoProductGetReq request = new HuiDingHuoProductGetReq();
            request.setIds(CollUtil.newArrayList(productId));
            HuiDingHuoProductDetailRes response = HuiDingHuoGoodsUtils.getProductById(request);

            if (response == null || CollUtil.isEmpty(response.getData())) {
                return null;
            }

            Item item = JSONUtil.toBean(JSONUtil.toJsonStr(CollUtil.getFirst(response.getData())), Item.class);
            return HuiDingHuoGoodsSnapshotConverter.toSnapshot(item);
        } catch (Exception e) {
            log.error("获取商品信息失败，productId={}", productId, e);
            return null;
        }
    }

    @Override
    public List<PalletCategory> getCategoryList() {
        try {
            HuiDingHuoGetCategoryListReq request = new HuiDingHuoGetCategoryListReq();
            HuiDingHuoGetCategoryListRes response = HuiDingHuoGoodsUtils.getCategoryList(request);

            if (response == null || response.getData() == null) {
                return new ArrayList<>();
            }

            return TransferUtils.transfers(response.getData(), PalletCategory.class);
        } catch (Exception e) {
            log.error("获取类目列表失败", e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<PalletBrand> getBrandList(int page, int limit) {
        try {
            HuiDingHuoGetBrandListReq request = new HuiDingHuoGetBrandListReq();
            request.setPage(page);
            request.setLimit(limit);
            HuiDingHuoGetBrandListRes response = HuiDingHuoGoodsUtils.getBrandList(request);

            if (response == null || response.getData() == null) {
                return new ArrayList<>();
            }

            return TransferUtils.transfers(response.getData().getDataList(), PalletBrand.class);
        } catch (Exception e) {
            log.error("获取品牌列表失败，page={}, limit={}", page, limit, e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<PalletBrand> getBrands(List<String> brandIds) {
        try {
            HuiDingHuoGetBrandsReq request = new HuiDingHuoGetBrandsReq();
            request.setIds(brandIds);
            HuiDingHuoGetBrandsRes response = HuiDingHuoGoodsUtils.getBrands(request);

            if (response == null || response.getData() == null) {
                return new ArrayList<>();
            }

            return TransferUtils.transfers(response.getData(), PalletBrand.class);
        } catch (Exception e) {
            log.error("获取品牌信息失败，brandIds={}", brandIds, e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<PalletChannelType> getChannelTypeList() {
        try {
            HuiDingHuoGetChannelTypeListReq request = new HuiDingHuoGetChannelTypeListReq();
            HuiDingHuoGetChannelTypeListRes response = HuiDingHuoGoodsUtils.getChannelTypeList(request);

            if (response == null || response.getData() == null) {
                return new ArrayList<>();
            }

            return TransferUtils.transfers(response.getData(), PalletChannelType.class);
        } catch (Exception e) {
            log.error("获取渠道类型列表失败", e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<PalletAreaAddress> getAreaAddressList() {
        try {
            HuiDingHuoAreaAddressListReq request = new HuiDingHuoAreaAddressListReq();
            HuiDingHuoAreaAddressListRes response = HuiDingHuoGoodsUtils.getAreaAddressList(request);

            if (response == null || response.getData() == null) {
                return new ArrayList<>();
            }

            return TransferUtils.transfers(response.getData().getAddressList(), PalletAreaAddress.class);
        } catch (Exception e) {
            log.error("获取地区列表失败", e);
            return new ArrayList<>();
        }
    }
}