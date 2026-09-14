package com.newzkl.platform.plugin.hdh.spi;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.goods.domain.spi.GoodsPalletApi;
import com.newzkl.platform.base.biz.goods.model.pallet.*;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.hdh.model.req.*;
import com.newzkl.platform.plugin.hdh.model.res.*;
import com.newzkl.platform.plugin.hdh.utils.HuiDingHuoGoodsUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 会订货商品 API 实现
 *
 * @author KC
 */
@Slf4j
@Component
public class HuiDingHuoGoodsApiImpl implements GoodsPalletApi {

    @Override
    public PalletProductDetail getProductById(String productId) {
        try {
            HuiDingHuoProductGetReq request = new HuiDingHuoProductGetReq();
            request.setIds(CollUtil.newArrayList(productId));
            HuiDingHuoProductDetailRes response = HuiDingHuoGoodsUtils.getProductById(request);

            if (response == null || response.getData() == null) {
                return null;
            }

            return TransferUtils.transfer(response.getData(), PalletProductDetail.class);
        } catch (Exception e) {
            log.error("获取商品信息失败，productId={}", productId, e);
            return null;
        }
    }

    @Override
    public List<PalletProductDetail> batchGetProducts(List<String> productIds) {
        try {
            HuiDingHuoProductBatchGetReq request = new HuiDingHuoProductBatchGetReq();
//            request.setItemIds(productIds);
            HuiDingHuoProductBatchRes response = HuiDingHuoGoodsUtils.batchGetProducts(request);

            if (response == null || response.getData() == null) {
                return new ArrayList<>();
            }

            return TransferUtils.transfers(response.getData().getItemList(), PalletProductDetail.class);
        } catch (Exception e) {
            log.error("批量获取商品信息失败，productIds={}", productIds, e);
            return new ArrayList<>();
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