package com.newzkl.platform.plugin.notification.dynamic.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.notification.dynamic.domain.service.DynamicConfigDomain;
import com.newzkl.platform.plugin.notification.dynamic.model.req.DynamicConfigToggleReq;
import com.newzkl.platform.plugin.notification.dynamic.model.res.DynamicConfigRes;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 动态类型开关配置控制器
 *
 * <p>仅平台端可调, 开关即时生效(查询侧直查无缓存)</p>
 *
 * @author noah
 */
@RoleLimit(client = AccountEnum.Client.ADMIN)
@RestController("notificationPluginDynamicConfigController")
@RequestMapping("/admin/dynamic")
@RequiredArgsConstructor
public class DynamicConfigController {

    private final DynamicConfigDomain dynamicConfigDomain;

    /**
     * 全部类型开关配置
     *
     * @return 全枚举类型集合, 未配置类型展示默认启用
     */
    @GetMapping("/config")
    public PlatformResult<List<DynamicConfigRes>> list() {
        return PlatformResult.success(dynamicConfigDomain.list());
    }

    /**
     * 切换类型开关
     *
     * @param req 切换入参
     * @return 空
     */
    @PutMapping("/config")
    public PlatformResult<Void> toggle(@Valid @RequestBody DynamicConfigToggleReq req) {
        dynamicConfigDomain.toggle(req.getTypeCode(), Boolean.TRUE.equals(req.getEnabled()));
        return PlatformResult.success();
    }
}
