package com.newzkl.platform.plugin.wxapp.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.service.ArticleDomain;
import com.newzkl.platform.base.biz.content.model.query.ArticleQuery;
import com.newzkl.platform.base.biz.content.model.res.ArticleRes;
import com.newzkl.platform.base.biz.content.model.res.ArticleVO;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小程序文章接口
 */
@RestController
@RequestMapping("/wxapi")
@RequiredArgsConstructor
public class WxappArticleController {

    private final ArticleDomain articleDomain;

    /**
     * 获取文章详情
     *
     * @param id 主键ID
     * @return 文章详情
     */
    @GetMapping("/admin/article/getArticleById")
    public PlatformResult<ArticleRes> getArticleById(@RequestParam Long id) {
        return PlatformResult.success(articleDomain.getArticleById(id));
    }

    /**
     * 分页查询文章
     *
     * @param query 分页查询条件
     * @return 分页结果
     */
    @PostMapping("/admin/article/page")
    public PlatformResult<Page<ArticleRes>> getArticlePage(@RequestBody ArticleQuery query) {
        return PlatformResult.success(articleDomain.getArticlePage(query));
    }

    /**
     * 文章热榜列表
     *
     * @return 文章视图列表
     */
    @GetMapping("/admin/article/hotList")
    public PlatformResult<List<ArticleVO>> getArticleHotList() {
        return PlatformResult.success(articleDomain.getArticleHotList());
    }
}
