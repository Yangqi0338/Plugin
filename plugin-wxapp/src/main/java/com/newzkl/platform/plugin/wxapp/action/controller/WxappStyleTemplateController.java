package com.newzkl.platform.plugin.wxapp.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.plugin.ruleTemplate.application.service.StoreStyleTemplateService;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleAppDetailRes;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序门店样式接口
 */
@RestController
@RequestMapping("/wxapi/store/styleTemplate")
@RequiredArgsConstructor
public class WxappStyleTemplateController {

    private final StoreStyleTemplateService templateService;

    /**
     * 获取默认门店首页样式
     *
     * @return 门店首页样式
     */
    @GetMapping("/getStyle")
    public PlatformResult<StoreStyleAppDetailRes> getStyle() {
        return PlatformResult.success(templateService.getStyle(null));
    }
}
