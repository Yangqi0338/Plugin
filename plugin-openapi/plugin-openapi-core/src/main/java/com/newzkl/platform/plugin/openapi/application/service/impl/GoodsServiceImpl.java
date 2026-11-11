package com.newzkl.platform.plugin.openapi.application.service.impl;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletAreaAddress;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletBrand;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletChannelType;
import com.newzkl.platform.base.biz.market.domain.relation.GoodsRelationDomain;
import com.newzkl.platform.base.common.ddd.facade.ApiCategoryVO;
import com.newzkl.platform.base.common.ddd.facade.ApiChannelSpuRelationVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuStateVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.MarketRpcVO;
import com.newzkl.platform.base.common.ddd.facade.SelectListApiReq;
import com.newzkl.platform.plugin.openapi.application.service.IGoodsService;
import com.newzkl.platform.plugin.openapi.domain.adapt.api.GoodsApi;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 商品
 *
 * @author muc_fang
 */
@Service("openApiGoodsService")
@RequiredArgsConstructor
public class GoodsServiceImpl implements IGoodsService {

    private final GoodsApi goodsApi;

    @Override
    public Page<ApiChannelSpuRelationVO> selectList(Long accountId, SelectListApiReq selectListApiReq) {
        return goodsApi.selectList(accountId, selectListApiReq);
    }

    @Override
    public List<ApiSpuVO> spuList(Long accountId, List<Long> spuIdList) {
        return goodsApi.spuList(accountId, spuIdList);
    }

    @Override
    public List<ApiSkuVO> skuList(Long accountId, List<Long> spuIdList, String itemCode) {
        return goodsApi.skuList(accountId, spuIdList, itemCode);
    }

    @Override
    public ApiSpuDetailVO spuDetail(Long accountId, Long spuId) {
        return goodsApi.spuDetail(accountId, spuId);
    }

    @Override
    public List<ApiSpuStateVO> spuSaleState(Long accountId, List<Long> spuIdList) {
        return goodsApi.spuSaleState(accountId, spuIdList);
    }

    @Override
    public List<ApiCategoryVO> categoryList(Long accountId, Long pid) {
        return goodsApi.categoryList(accountId, pid);
    }


    @Override
    public List<MarketRpcVO> queryAccountBindMarket(Long accountId) {
        return goodsApi.queryAccountBindMarket(accountId);
    }

    @Override
    public List<PalletBrand> brandList(Long accountId, int page, int limit) {
        return goodsApi.brandList(accountId, page, limit);
    }

    @Override
    public List<PalletBrand> brands(Long accountId, List<String> brandIds) {
        return goodsApi.brands(accountId, brandIds);
    }

    @Override
    public List<PalletChannelType> channelTypeList(Long accountId) {
        return goodsApi.channelTypeList(accountId);
    }

    @Override
    public List<PalletAreaAddress> areaList(Long accountId) {
        return goodsApi.areaList(accountId);
    }

    @Override
    public Page<ApiSpuDetailVO> storeGoodsList(Long accountId, SelectListApiReq req) {
        return goodsApi.storeGoodsList(accountId, req);
    }
}
