package com.newzkl.platform.plugin.wxapp.action.controller;

import com.newzkl.platform.base.biz.content.action.config.BannerProperties;
import com.newzkl.platform.base.biz.content.domain.service.BannerDomain;
import com.newzkl.platform.base.biz.content.model.query.BannerQuery;
import com.newzkl.platform.base.biz.content.model.res.BannerRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小程序轮播图接口
 */
@RestController
@RequestMapping("/wxapi/admin/banner")
@RequiredArgsConstructor
public class WxappBannerController {

    private final BannerDomain bannerDomain;
    private final BannerProperties bannerProperties;

    /**
     * 查询已启用轮播图
     *
     * @param query 业务类型查询条件
     * @return 已启用轮播图列表
     */
    @PostMapping("/list")
    public PlatformResult<List<BannerRes>> list(@Valid @RequestBody BannerQuery query) {
        return PlatformResult.success(bannerDomain.listEnabled(query.getBizType(),
                bannerProperties.maxEnabledCount(query.getBizType())));
    }
}
