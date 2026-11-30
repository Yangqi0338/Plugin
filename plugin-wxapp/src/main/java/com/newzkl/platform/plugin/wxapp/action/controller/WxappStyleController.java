package com.newzkl.platform.plugin.wxapp.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StyleDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序样式详情接口
 */
@RestController
@RequestMapping("/wxapi/style")
@RequiredArgsConstructor
public class WxappStyleController {

    private final StyleDomain styleDomain;

    /**
     * 按样式编码查询详情
     *
     * @param storeStyleCode 样式编码
     * @return 样式详情
     */
    @GetMapping("/getByStyleCode")
    public PlatformResult<StyleDTO> getByStyleCode(@RequestParam String storeStyleCode) {
        return PlatformResult.success(styleDomain.detail(storeStyleCode));
    }
}
