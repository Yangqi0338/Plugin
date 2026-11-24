package com.newzkl.platform.plugin.openapi.action.controller;

import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletAreaAddress;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletBrand;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletChannelType;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.GoldVO;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.facade.ApiCategoryVO;
import com.newzkl.platform.base.common.ddd.facade.ApiChannelSpuRelationVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuStateVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.MarketRpcVO;
import com.newzkl.platform.base.common.ddd.facade.SelectListApiReq;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.plugin.openapi.action.cmd.GoodsCmd;
import com.newzkl.platform.plugin.openapi.application.service.IGoodsService;
import com.newzkl.platform.plugin.openapi.model.constants.Constants;
import com.newzkl.platform.plugin.openapi.model.paths.OpenApiPaths;
import com.newzkl.platform.plugin.openapi.model.util.DeveloperContextUtil;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;

/**
 * 开放平台-商品
 * @author muc_fang
 */
@RestController("openApiGoodsController")
@RequestMapping(OpenApiPaths.Goods.BASE)
@Validated
public class GoodsController {

    private final IGoodsService goodsService;

    public GoodsController(IGoodsService goodsService) {
        this.goodsService = goodsService;
    }

    /**
     * 查询选品列表
     */
    @PostMapping(OpenApiPaths.Goods.SELECT_LIST)
    public PlatformResult<Page<ApiChannelSpuRelationVO>> selectList(@RequestBody SelectListApiReq selectListApiReq) {
        Long accountId = DeveloperContextUtil.get(Constants.ACCOUNT_ID, Long.class);
        Page<ApiChannelSpuRelationVO> page = goodsService.selectList(accountId, selectListApiReq);
        // 黄金专区填充金价更新时间
        Object goldPriceUpdateTime = RedisUtil.get(RedisEnum.Key.GOLD_UPDATE_TIME.getCode());
        page.getRecords().forEach(x -> {
            if(MarketEnum.MarketTypeEnum.GOLD_ZONE == x.getMarketType()){
                x.setGoldPriceUpdateTime(Objects.toString(goldPriceUpdateTime, null));
            }
        });
        return PlatformResult.success(page);
    }

    /**
     * 查询SPU列表
     */
    @PostMapping(OpenApiPaths.Goods.SPU_LIST)
    public PlatformResult<List<ApiSpuVO>> spuList(@RequestBody GoodsCmd.SpuIdListReq spuIdListReq) {
        Long accountId = DeveloperContextUtil.get(Constants.ACCOUNT_ID, Long.class);
        return PlatformResult.success(goodsService.spuList(accountId, spuIdListReq.getSpuIdList()));
    }
    /**
     * 查询SKU列表
     */
    @PostMapping(OpenApiPaths.Goods.SKU_LIST)
    public PlatformResult<List<ApiSkuVO>> skuList(@RequestBody GoodsCmd.SpuIdListReq spuIdsReq) {
        Long accountId = DeveloperContextUtil.get(Constants.ACCOUNT_ID, Long.class);
        return PlatformResult.success(goodsService.skuList(accountId, spuIdsReq.getSpuIdList(), spuIdsReq.getItemCode()));
    }
    /**
     * 查询SPU详情
     */
    @PostMapping(OpenApiPaths.Goods.SPU_DETAIL)
    public PlatformResult<ApiSpuDetailVO> spuDetail(@RequestBody GoodsCmd.SpuIdReq spuId) {
        Long accountId = DeveloperContextUtil.get(Constants.ACCOUNT_ID, Long.class);
        return PlatformResult.success(goodsService.spuDetail(accountId, spuId.getSpuId()));
    }
    /**
     * 查询SPU销售状态
     */
    @PostMapping(OpenApiPaths.Goods.SPU_SALE_STATE)
    public PlatformResult<List<ApiSpuStateVO>> spuSaleState(@RequestBody GoodsCmd.SpuIdListReq spuIdListReq) {
        Long accountId = DeveloperContextUtil.get(Constants.ACCOUNT_ID, Long.class);
        return PlatformResult.success(goodsService.spuSaleState(accountId, spuIdListReq.getSpuIdList()));
    }
    /**
     * 查询分类
     */
    @PostMapping(OpenApiPaths.Goods.CATEGORY_LIST)
    public PlatformResult<List<ApiCategoryVO>> categoryList(@RequestBody GoodsCmd.CategoryListReq categoryListReq) {
        Long accountId = DeveloperContextUtil.get(Constants.ACCOUNT_ID, Long.class);
        return PlatformResult.success(goodsService.categoryList(accountId, categoryListReq.getPid()));
    }

    /**
     * 修改选品商品标签（已废弃，永远返回成功）
     */
    @PostMapping(OpenApiPaths.Goods.UPDATE_MARKET_GOODS_LABEL)
    public PlatformResult<Void> updateMarketGoodsLabel(@RequestBody GoodsCmd.MarketGoodsInfoReq marketGoodsInfoReq) {
        // 逻辑已废弃，直接返回成功
        return PlatformResult.success();
    }

    /**
     * 查询专区列表
     */
    @PostMapping(OpenApiPaths.Goods.QUERY_ACCOUNT_BIND_MARKET)
    public PlatformResult<List<MarketRpcVO>> queryAccountBindMarket() {
        return PlatformResult.success(goodsService.queryAccountBindMarket(DeveloperContextUtil.get(Constants.ACCOUNT_ID, Long.class)));
    }

    /**
     * 品牌分页列表
     */
    @PostMapping(OpenApiPaths.Goods.BRAND_LIST)
    public PlatformResult<List<PalletBrand>> brandList(@RequestBody GoodsCmd.BrandListReq req) {
        Long accountId = DeveloperContextUtil.get(Constants.ACCOUNT_ID, Long.class);
        return PlatformResult.success(goodsService.brandList(accountId, req.getPageNo(), req.getLimit()));
    }

    /**
     * 批量获取品牌
     */
    @PostMapping(OpenApiPaths.Goods.BRANDS)
    public PlatformResult<List<PalletBrand>> brands(@RequestBody GoodsCmd.BrandIdsReq req) {
        Long accountId = DeveloperContextUtil.get(Constants.ACCOUNT_ID, Long.class);
        return PlatformResult.success(goodsService.brands(accountId, req.getBrandIds()));
    }

    /**
     * 渠道类型列表
     */
    @PostMapping(OpenApiPaths.Goods.CHANNEL_TYPE_LIST)
    public PlatformResult<List<PalletChannelType>> channelTypeList() {
        Long accountId = DeveloperContextUtil.get(Constants.ACCOUNT_ID, Long.class);
        return PlatformResult.success(goodsService.channelTypeList(accountId));
    }

    /**
     * 省市区地址列表
     */
    @PostMapping(OpenApiPaths.Goods.AREA_LIST)
    public PlatformResult<List<PalletAreaAddress>> areaList() {
        Long accountId = DeveloperContextUtil.get(Constants.ACCOUNT_ID, Long.class);
        return PlatformResult.success(goodsService.areaList(accountId));
    }

    /**
     * store_goods 列表查询（返回完整商品信息）
     */
    @PostMapping(OpenApiPaths.Goods.STORE_GOODS_LIST)
    public PlatformResult<Page<ApiSpuDetailVO>> storeGoodsList(@RequestBody @Validated GoodsCmd.StoreGoodsListReq req) {
        Long accountId = DeveloperContextUtil.get(Constants.ACCOUNT_ID, Long.class);
        SecurityContextHolder.set(TokenConstants.DETAILS_CLIENT, AccountEnum.Client.CHANNEL);
        SelectListApiReq apiReq = new SelectListApiReq();
        apiReq.setPageNo(req.getPageNo());
        apiReq.setPageSize(req.getPageSize());
        apiReq.setSpuIdList(req.getSpuIdList());
        apiReq.setSpuName(req.getSpuName());
        apiReq.setSpuState(req.getSpuState());

        return PlatformResult.success(goodsService.storeGoodsList(accountId, apiReq));
    }
}

