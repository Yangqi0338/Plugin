package com.newzkl.platform.plugin.appmarket.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.appmarket.action.cmd.AppMarketTypeConfigSaveCommand;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketTypeConfigDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketBaseConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketTypeDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 应用市场类型配置控制器 (管理端)
 *
 * <p>类型基础配置按应用类型唯一, 该类型下全部活动共享</p>
 *
 * @author noah
 */
@RestController
@RequestMapping("/appmarket/type")
@RequiredArgsConstructor
@FuncPermission(value = "应用市场类型配置", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
public class AppMarketTypeController {

    private final AppMarketTypeConfigDomain appMarketTypeConfigDomain;

    /**
     * 查询应用类型及基础配置
     *
     * @return 应用类型列表, 未配置的类型基础配置为空
     */
    @GetMapping("/list")
    @FuncPermission(value = "应用市场类型列表", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<List<AppMarketTypeDTO>> list() {
        return PlatformResult.success(appMarketTypeConfigDomain.typeList());
    }

    /**
     * 按应用类型查询基础配置
     *
     * @param appType 应用类型编码
     * @return 类型基础配置, 未配置时为空
     */
    @GetMapping("/config")
    @FuncPermission(value = "查询应用市场类型基础配置", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<AppMarketBaseConfig> config(@RequestParam("appType") Integer appType) {
        return PlatformResult.success(appMarketTypeConfigDomain.baseConfig(appType));
    }

    /**
     * 保存类型基础配置
     *
     * @param command 保存命令
     * @return 操作结果
     */
    @PostMapping("/config/save")
    @FuncPermission(value = "保存应用市场类型基础配置", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Object> save(@Valid @RequestBody AppMarketTypeConfigSaveCommand command) {
        appMarketTypeConfigDomain.saveBaseConfig(command.getAppType(), command.getBaseConfig());
        return PlatformResult.success();
    }
}
