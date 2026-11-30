package com.newzkl.platform.plugin.wxapp.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.application.service.StoreGoodsService;
import com.newzkl.platform.base.biz.store.application.service.StoreGoodsTagService;
import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.biz.store.model.query.DistributionRandomQuery;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.res.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.store.model.vo.DistributionRandomVO;
import com.newzkl.platform.base.biz.store.model.vo.StoreGoodsRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.evidence.ChainEvidenceView;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序铺货商品接口
 */
@RestController
@RequestMapping("/wxapi/distribution")
@RequiredArgsConstructor
public class WxappStoreGoodsController {

    private final StoreGoodsService storeGoodsService;
    private final StoreGoodsDomain storeGoodsDomain;
    private final StoreGoodsTagService tagService;

    /**
     * 铺货列表随机查询
     *
     * @param query 查询条件
     * @return 随机铺货分页列表
     */
    @ChainEvidenceView
    @PostMapping("/randomSelectedGoodsList")
    public PlatformResult<Page<DistributionRandomVO>> randomSelectedGoodsList(
            @RequestBody DistributionRandomQuery query) {
        return PlatformResult.success(storeGoodsDomain.randomSelectedGoodsPage(query));
    }

    /**
     * 查询铺货列表
     *
     * @param query 查询条件
     * @return 铺货分页列表
     */
    @ChainEvidenceView
    @PostMapping("/queryDistributions")
    public PlatformResult<Page<StoreGoodsRes>> queryDistributions(@RequestBody StoreGoodsQuery query) {
        return PlatformResult.success(tagService.fill(storeGoodsDomain.queryDistributions(query)));
    }

    /**
     * 商品详情
     *
     * @param goodsId 商品ID
     * @param storeId 门店ID
     * @param activityId 活动ID, 可空
     * @return 商品详情
     */
    @ChainEvidenceView
    @GetMapping("/getDistributionGoodsDetail")
    public PlatformResult<DistributionGoodsDetailRes> getDistributionGoodsDetail(
            @RequestParam("goodsId") Long goodsId,
            @RequestParam(value = "storeId", required = false) Long storeId,
            @RequestParam(value = "activityId", required = false) Long activityId) {
        return PlatformResult.success(storeGoodsService.getDistributionGoodsDetail(storeId, goodsId, activityId));
    }
}
