package com.newzkl.platform.plugin.wxapp.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreCategoryDomain;
import com.newzkl.platform.base.biz.store.model.query.StoreCategoryQuery;
import com.newzkl.platform.base.biz.store.model.res.StoreCategoryRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序门店分类接口
 */
@RestController
@RequestMapping("/wxapi/storeCategory")
@RequiredArgsConstructor
public class WxappStoreCategoryController {

    private final StoreCategoryDomain storeCategoryDomain;

    /**
     * 查询门店分类分页列表
     *
     * @param query 查询条件
     * @return 分类分页列表
     */
    @PostMapping("/queryPage")
    public PlatformResult<Page<StoreCategoryRes>> queryPage(@RequestBody StoreCategoryQuery query) {
        return PlatformResult.success(storeCategoryDomain.queryPage(query));
    }
}
