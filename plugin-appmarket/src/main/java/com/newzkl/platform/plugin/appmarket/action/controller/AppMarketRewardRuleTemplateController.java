package com.newzkl.platform.plugin.appmarket.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.appmarket.action.cmd.AppMarketRewardRuleTemplateCreateCommand;
import com.newzkl.platform.plugin.appmarket.action.cmd.AppMarketRewardRuleTemplateDeleteCommand;
import com.newzkl.platform.plugin.appmarket.action.cmd.AppMarketRewardRuleTemplateUpdateCommand;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketRewardRuleTemplateDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateDTO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketRewardRuleTemplateQuery;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 奖励发放规则模板控制器 (管理端)
 *
 * <p>模板平台级全局共享, 金豆规则固定单笔 100%, 仅 CCI 分笔规则可配置</p>
 *
 * @author noah
 */
@RestController
@RequestMapping("/appmarket/reward-rule-template")
@RequiredArgsConstructor
// TODO 身份架构改造完成后收紧模板配置接口权限, 当前沿用 appmarket 既有 ADMIN + MMT_CHANNEL
@FuncPermission(value = "奖励发放规则模板配置", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
public class AppMarketRewardRuleTemplateController {

    private final AppMarketRewardRuleTemplateDomain appMarketRewardRuleTemplateDomain;

    /**
     * 创建模板
     *
     * @param command 创建命令
     * @return 新模板ID
     */
    @PostMapping("/create")
    @FuncPermission(value = "创建奖励发放规则模板", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Long> create(@Valid @RequestBody AppMarketRewardRuleTemplateCreateCommand command) {
        return PlatformResult.success(
                appMarketRewardRuleTemplateDomain.create(command.getName(), command.getConfig()));
    }

    /**
     * 更新模板
     *
     * @param command 更新命令
     * @return 操作结果
     */
    @PostMapping("/update")
    @FuncPermission(value = "更新奖励发放规则模板", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Object> update(@Valid @RequestBody AppMarketRewardRuleTemplateUpdateCommand command) {
        appMarketRewardRuleTemplateDomain.update(command.getId(), command.getName(), command.getConfig());
        return PlatformResult.success();
    }

    /**
     * 逻辑删除模板
     *
     * @param command 删除命令
     * @return 操作结果
     */
    @PostMapping("/delete")
    @FuncPermission(value = "删除奖励发放规则模板", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Object> delete(@Valid @RequestBody AppMarketRewardRuleTemplateDeleteCommand command) {
        appMarketRewardRuleTemplateDomain.delete(command.getId());
        return PlatformResult.success();
    }

    /**
     * 分页查询模板
     *
     * @param query 查询条件
     * @return 模板分页
     */
    @PostMapping("/page")
    @FuncPermission(value = "分页查询奖励发放规则模板", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Page<AppMarketRewardRuleTemplateDTO>> page(
            @RequestBody AppMarketRewardRuleTemplateQuery query) {
        return PlatformResult.success(appMarketRewardRuleTemplateDomain.page(query));
    }

    /**
     * 查询模板详情
     *
     * @param id 模板ID
     * @return 模板详情
     */
    @GetMapping("/detail")
    @FuncPermission(value = "奖励发放规则模板详情", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<AppMarketRewardRuleTemplateDTO> detail(@RequestParam("id") Long id) {
        return PlatformResult.success(appMarketRewardRuleTemplateDomain.detail(id));
    }
}
