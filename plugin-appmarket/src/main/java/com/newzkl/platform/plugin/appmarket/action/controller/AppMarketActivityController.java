package com.newzkl.platform.plugin.appmarket.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.appmarket.action.cmd.AppMarketActivityCreateCommand;
import com.newzkl.platform.plugin.appmarket.action.cmd.AppMarketActivityUpdateCommand;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketActivityDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketActivityDTO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketActivityQuery;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 应用活动控制器 (管理端)
 *
 * <p>活动直接归属应用类型, 详细配置为全类型通用结构</p>
 *
 * @author noah
 */
@RestController
@RequestMapping("/appmarket/activity")
@RequiredArgsConstructor
@FuncPermission(value = "应用市场活动配置", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
public class AppMarketActivityController {

    private final AppMarketActivityDomain appMarketActivityDomain;

    /**
     * 创建活动
     *
     * @param command 创建命令
     * @return 新活动ID
     */
    @PostMapping("/create")
    @FuncPermission(value = "创建应用市场活动", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Long> create(@Valid @RequestBody AppMarketActivityCreateCommand command) {
        return PlatformResult.success(appMarketActivityDomain.create(command.getAppType(), command.getName(),
                command.getStatus(), command.getDetailConfig()));
    }

    /**
     * 更新活动
     *
     * @param command 更新命令
     * @return 操作结果
     */
    @PostMapping("/update")
    @FuncPermission(value = "更新应用市场活动", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Object> update(@Valid @RequestBody AppMarketActivityUpdateCommand command) {
        appMarketActivityDomain.update(command.getId(), command.getAppType(), command.getName(),
                command.getStatus(), command.getDetailConfig());
        return PlatformResult.success();
    }

    /**
     * 活动分页
     *
     * @param query 查询条件
     * @return 活动分页
     */
    @PostMapping("/page")
    @FuncPermission(value = "应用市场活动分页", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Page<AppMarketActivityDTO>> page(@RequestBody AppMarketActivityQuery query) {
        return PlatformResult.success(appMarketActivityDomain.page(query));
    }

    /**
     * 活动详情
     *
     * @param id 活动ID
     * @return 活动详情, 含类型基础配置
     */
    @GetMapping("/detail")
    @FuncPermission(value = "应用市场活动详情", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<AppMarketActivityDTO> detail(@RequestParam("id") Long id) {
        return PlatformResult.success(appMarketActivityDomain.detail(id));
    }
}
