package com.newzkl.platform.plugin.appmarket.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.appmarket.action.cmd.AppMarketAppCreateCommand;
import com.newzkl.platform.plugin.appmarket.action.cmd.AppMarketAppUpdateCommand;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketAppDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppListDTO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketAppQuery;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketStorePageQuery;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketStoreRes;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 应用市场应用控制器 (管理端)
 *
 * <p>合伙人活动、线上门店与店铺分佣模板统一按应用管理, appType 区分配置形态</p>
 *
 * @author noah
 */
@RestController
@RequestMapping("/appmarket/app")
@RequiredArgsConstructor
@FuncPermission(value = "应用市场应用配置", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
public class AppMarketAppController {

    private final AppMarketAppDomain appMarketAppDomain;

    /**
     * 创建应用
     *
     * @param command 创建命令
     * @return 新应用ID
     */
    @PostMapping("/create")
    @FuncPermission(value = "创建应用市场应用", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Long> create(@Valid @RequestBody AppMarketAppCreateCommand command) {
        return PlatformResult.success(appMarketAppDomain.create(command.getAppType(), command.getName(),
                command.getDescription(), command.getStatus(), command.getEffectiveTime(),
                command.getDetailConfig()));
    }

    /**
     * 更新应用
     *
     * @param command 更新命令
     * @return 操作结果
     */
    @PostMapping("/update")
    @FuncPermission(value = "更新应用市场应用", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Object> update(@Valid @RequestBody AppMarketAppUpdateCommand command) {
        appMarketAppDomain.update(command.getId(), command.getAppType(), command.getName(),
                command.getDescription(), command.getStatus(), command.getEffectiveTime(),
                command.getDetailConfig());
        return PlatformResult.success();
    }

    /**
     * 应用分页
     *
     * @param query 查询条件
     * @return 应用摘要分页, 不含详细配置
     */
    @PostMapping("/page")
    @FuncPermission(value = "应用市场应用分页", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Page<AppMarketAppListDTO>> page(@RequestBody AppMarketAppQuery query) {
        return PlatformResult.success(appMarketAppDomain.page(query));
    }

    /**
     * 应用详情
     *
     * @param id 应用ID
     * @return 应用详情, 含类型基础配置
     */
    @GetMapping("/detail")
    @FuncPermission(value = "应用市场应用详情", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<AppMarketAppDTO> detail(@RequestParam("id") Long id) {
        return PlatformResult.success(appMarketAppDomain.detail(id));
    }

    /**
     * 门店分页
     *
     * <p>供应用配置选择门店, 名称模糊匹配; 门店域当前无状态与线上线下字段, 全量返回</p>
     *
     * @param query 名称与分页入参
     * @return 门店分页
     */
    @PostMapping("/storePage")
    @FuncPermission(value = "应用市场门店查询", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Page<AppMarketStoreRes>> storePage(@RequestBody AppMarketStorePageQuery query) {
        return PlatformResult.success(appMarketAppDomain.pageStores(query));
    }
}
