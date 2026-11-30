package com.newzkl.platform.plugin.wxapp.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.service.ArticleCategoryDomain;
import com.newzkl.platform.base.biz.content.model.query.ArticleCategoryQuery;
import com.newzkl.platform.base.biz.content.model.res.ArticleCategoryRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序文章分类接口
 */
@RestController
@RequestMapping("/wxapi/admin/article/category")
@RequiredArgsConstructor
public class WxappArticleCategoryController {

    private final ArticleCategoryDomain articleCategoryDomain;

    /**
     * 分页查询文章分类列表
     *
     * @param query 分页查询条件
     * @return 分页结果
     */
    @PostMapping("/page")
    public PlatformResult<Page<ArticleCategoryRes>> getCategoryPage(@RequestBody ArticleCategoryQuery query) {
        return PlatformResult.success(articleCategoryDomain.getCategoryPage(query));
    }
}
