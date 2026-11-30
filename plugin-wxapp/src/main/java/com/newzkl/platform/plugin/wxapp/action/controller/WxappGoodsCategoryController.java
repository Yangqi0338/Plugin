package com.newzkl.platform.plugin.wxapp.action.controller;

import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.query.spu.SpuCategoryQuery;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.SpuCategoryVO;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小程序商品分类接口
 */
@RestController
@RequestMapping("/wxapi/goods/category")
@RequiredArgsConstructor
public class WxappGoodsCategoryController {

    private final SpuDomain spuDomain;

    /**
     * 分类树列表
     *
     * @param categoryQuery 分类查询条件
     * @return 分类树
     */
    @PostMapping("/categoryList")
    public PlatformResult<List<SpuCategoryVO>> categoryList(@RequestBody SpuCategoryQuery categoryQuery) {
        return PlatformResult.success(spuDomain.categoryTree(categoryQuery));
    }
}
