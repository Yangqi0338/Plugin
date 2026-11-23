package com.newzkl.platform.plugin.notification.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.plugin.notification.domain.service.DynamicQueryDomain;
import com.newzkl.platform.plugin.notification.model.res.DynamicRes;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 跑马灯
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
