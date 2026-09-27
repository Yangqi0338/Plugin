package com.newzkl.platform.plugin.ruleTemplate.action;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.req.CodeCommand;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.ruleTemplate.application.service.StoreStyleService;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StoreStyleDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleCreateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleUpdateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.ModelShopStyleRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 门店样式控制器
 *
 * <p>迁移自 Base {@code com.newzkl.platform.base.biz.store.action.controller.StoreStyleController},
 * 端点路径与 HTTP 方法逐字保留。新增复制、删除、发布、使用功能。</p>
 *
 * @author KC
 */
@RestController
@RequestMapping("/storeStyle")
@RequiredArgsConstructor
@Slf4j
@FuncPermission("门店样式")
public class StoreStyleController {

    private final StoreStyleDomain storeStyleDomain;
    private final StoreStyleService storeStyleService;

    /**
     * 门店样式列表查询
     *
     * @param query 分页查询入参
     * @return 门店样式分页
     */
    @PostMapping("/storeStylePage")
    public PlatformResult<Page<StoreStyleRes>> storeStylePage(@Validated @RequestBody StoreStyleQuery query) {
        if (SecurityUtils.getClient() != AccountEnum.Client.ADMIN && SecurityUtils.getClient() != AccountEnum.Client.MMT_CHANNEL) {
            query.setCreatorId(SecurityUtils.getAccountId());
            query.setClient(SecurityUtils.getClient());
        }
        if (query.getIsModelShop() == null) {
            query.setIsModelShop(CommonEnum.YesOrNo.NO);
        }
        return PlatformResult.success(storeStyleDomain.storeStylePage(query));
    }

    /**
     * 门店样式新增
     *
     * @param req 新增入参
     * @return 成功结果
     */
    @PostMapping("/create")
    @FuncPermission("新增门店样式")
    public PlatformResult<Void> create(@Validated @RequestBody StoreStyleCreateReq req) {
        storeStyleDomain.create(req);
        return PlatformResult.success();
    }

    /**
     * 门店样式修改
     *
     * @param req 修改入参
     * @return 成功结果
     */
    @PostMapping("/updateByCode")
    @FuncPermission("修改门店样式")
    public PlatformResult<Void> updateByCode(@Validated @RequestBody StoreStyleUpdateReq req) {
        storeStyleDomain.updateByCode(req);
        return PlatformResult.success();
    }

    /**
     * 获取样式详情
     *
     * @param storeStyleCode 样式编码
     * @return 样式详情
     */
    @GetMapping("/getByStyleCode")
    public PlatformResult<StoreStyleDTO> getByStyleCode(@RequestParam String storeStyleCode) {
        return PlatformResult.success(storeStyleDomain.getByStyleCode(storeStyleCode));
    }

    /**
     * 复制门店样式
     * @return 样式详情
     */
    @PostMapping("/copy")
    @FuncPermission("复制门店样式")
    public PlatformResult<String> copyStyle(@RequestBody CodeCommand command) {
        String newStyleCode = storeStyleService.copyStyle(command.getCode());
        return PlatformResult.success(newStyleCode);
    }

    /**
     * 删除门店样式
     * @return 样式详情
     */
    @PostMapping("/delete")
    @FuncPermission("删除门店样式")
    public PlatformResult<Void> deleteStyle(@RequestBody CodeCommand command) {
        storeStyleService.deleteStyle(command.getCode());
        return PlatformResult.success();
    }

    /**
     * 使用门店样式
     * @return 样式详情
     */
    @PostMapping("/use")
    @FuncPermission("使用门店样式")
    public PlatformResult<Void> useStyle(@RequestBody CodeCommand command) {
        storeStyleService.useStyle(command.getCode());
        return PlatformResult.success();
    }

    /**
     * 设置默认门店样式（只有 Admin 和 Mmt_channel 能够调用）
     * @return 样式详情
     */
    @RoleLimit(client = {AccountEnum.Client.MMT_CHANNEL, AccountEnum.Client.ADMIN})
    @PostMapping("/setDefaultStyle")
    @FuncPermission("设置默认门店样式")
    public PlatformResult<Void> setDefaultStyle(@RequestBody CodeCommand command) {
        storeStyleService.setDefaultStyle(command.getCode());
        return PlatformResult.success();
    }

    /**
     * 查询门店样式列表
     * @return 样式详情
     */
    @PostMapping("/list")
    @FuncPermission("查询门店样式列表")
    public PlatformResult<List<ModelShopStyleRes>> list(@RequestBody StoreStyleQuery query) {
        return PlatformResult.success(storeStyleService.queryStoreStyleList(query));
    }

    /**
     * 脉脉通商城页面获取门店样式
     *
     * @return 门店样式
     */
    @GetMapping("/getModelShopStyle")
    public PlatformResult<StoreStyleDTO> getModelShopStyle() {
        return PlatformResult.success(storeStyleService.getModelShopStyle());
    }
}