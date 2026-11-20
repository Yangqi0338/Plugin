package com.newzkl.platform.plugin.notification.dynamic.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.plugin.notification.dynamic.domain.service.DynamicQueryDomain;
import com.newzkl.platform.plugin.notification.dynamic.model.res.DynamicRes;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 智能可信动态控制器
 *
 * <p>工作台跑马灯轮询入口, 全局动态不绑定登录态, 各端登录用户可调</p>
 *
 * @author noah
 */
@RestController("notificationPluginDynamicController")
@RequestMapping("/dynamic")
@RequiredArgsConstructor
public class DynamicController {

    private final DynamicQueryDomain dynamicQueryDomain;

    /**
     * 最新可见动态
     *
     * @param size 条数, 默认 5
     * @return 动态集合, 文案已渲染
     */
    @GetMapping("/latest")
    public PlatformResult<List<DynamicRes>> latest(@RequestParam(defaultValue = "5") int size) {
        return PlatformResult.success(dynamicQueryDomain.latest(size));
    }
}
