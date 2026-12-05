package com.newzkl.platform.plugin.ruleTemplate.action;

import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.ruleTemplate.model.enums.StoreStyleTemplateEnum;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.req.CodeCommand;
import com.newzkl.platform.base.common.core.model.req.IdCommand;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleAppDetailRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleTemplateAppRes;
import java.util.List;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.plugin.ruleTemplate.application.service.StoreStyleTemplateService;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StoreStyleTemplateDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleTemplateQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.ApplyModelShopReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.AuditModelShopReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleTemplateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleTemplateRes;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 门店样式模板管理控制器
 *
 * <p>管理模板与样式集合、样板申请审核及模板发布；兼容历史 {@code /modelShop} 路径</p>
 *
 * @author KC
 */
@RestController
@RequestMapping("/store/styleTemplate")
@RequiredArgsConstructor
public class StoreStyleTemplateController {
    /**
     * 模板业务规则
     */
    private final StoreStyleTemplateDomain templateDomain;
    /**
     * 模板首页发布用例
     */
    private final StoreStyleTemplateService templateService;

    /**
     * 将模板设为系统默认模板
     *
     * <p>仅管理端可操作，所选模板须启用，原 DEFAULT 模板降为 ENABLE，样式状态不变</p>
     *
     * @param command 模板绑定的首页编码
     * @return 设置成功结果
     */
    @PostMapping("/setDefault")
    @FuncPermission("设置默认门店样式")
    public PlatformResult<Void> setDefault(@Valid @RequestBody CodeCommand command) {
        templateDomain.setDefault(command.getCode());
        return PlatformResult.success();
    }

    /**
     * [创建模板] 空建模板，或从已审核且启用的样板模板创建个人模板
     *
     * <p>空建时同步创建 HOME_PAGE；套用时复制全部样式并重建首页编码与样式列表
     * 新模板 type 为 REFERENCE，样式回绑新模板 ID</p>
     *
     * @param req 模板名称、描述及可选的源样板模板 ID
     * @return 创建后的模板，含首页编码及全部样式编码
     */
    @PostMapping("/create")
    public PlatformResult<StoreStyleTemplateDTO> create(@Valid @RequestBody StoreStyleTemplateReq req) {
        return PlatformResult.success(templateService.create(req));
    }

    /**
     * 模板详情
     *
     * <p>查询结果为空时由上游调用方按业务处理</p>
     *
     * @param code 模板 ID
     * @return 模板详情
     */
    @GetMapping("/detail")
    public PlatformResult<StoreStyleTemplateRes> detail(@RequestParam String code) {
        return PlatformResult.success(templateService.detail(code));
    }

    /**
     * 模板修改
     *
     * <p>个人模板仅创建人可修改；样板模板仅管理端可修改</p>
     *
     * @param req 模板 ID 及待修改字段
     * @return 修改成功结果
     */
    @PostMapping("/update")
    public PlatformResult<Void> update(@Valid @RequestBody StoreStyleTemplateReq req) {
        templateDomain.update(req);
        return PlatformResult.success();
    }


    /**
     * 模板分页
     *
     * <p>Web 端分页返回当前账号的普通模板与引用模板；样板模板走 queryModelShopPage</p>
     *
     * <p>主数据 StoreStyleTemplate，副数据 Style（模板内样式集合，无再关联）</p>
     *
     * @param query 模板筛选与分页条件，type 传普通模板或样板店模板
     * @return 模板分页，含每个模板的简易 styleList（id、styleCode、name、pageType）
     */
    @PostMapping("/page")
    public PlatformResult<Page<StoreStyleTemplateRes>> page(@RequestBody StoreStyleTemplateQuery query) {
        return PlatformResult.success(templateDomain.page(query));
    }


    /**
     * 删除模板及其全部样式
     *
     * <p>个人模板仅创建人可删除，样板模板仅管理端可删除；模板仅 ENABLE 或 DISABLE 状态可删除</p>
     *
     * @param code 待删除模板 ID
     * @return 删除成功结果
     */
    @GetMapping("/delete")
    public PlatformResult<Void> delete(@RequestParam String code) {
        templateDomain.delete(code);
        return PlatformResult.success();
    }

    /**
     * 复制模板的全部样式
     *
     * @param command 源模板绑定的首页编码，支持 code 或 codeList 首项
     * @return 新个人模板，含重建的首页与全部样式编码
     */
    @PostMapping("/copy")
    @FuncPermission("复制门店样式")
    public PlatformResult<StoreStyleTemplateDTO> copy(@RequestBody CodeCommand command) {
        return PlatformResult.success(templateService.copy(command.getCode()));
    }

    /**
     * 发布当前账号的门店首页样式
     *
     * <p>样板首页先复制完整模板、保存选品再发布；个人模板发布已绑定首页</p>
     *
     * @param command 样式编码，支持 code 或 codeList 首项
     * @return 使用或发布成功结果
     */
    @PostMapping("/use")
    @FuncPermission("使用门店样式")
    public PlatformResult<Void> use(@RequestBody CodeCommand command) {
        templateService.use(command.getCode());
        return PlatformResult.success();
    }

    /**
     * 查询当前账号的全部模板可展示列表
     *
     * <p>主数据 StoreStyleTemplate，附带绑定首页的展示信息</p>
     *
     * @param query 模板筛选条件，强制本人普通及引用模板并取消分页
     * @return 样式列表，含模板名称、预览图及使用标识
     */
    @PostMapping("/list")
    @FuncPermission("查询门店样式列表")
    public PlatformResult<List<StoreStyleTemplateAppRes>> list(@RequestBody StoreStyleTemplateQuery query) {
        return PlatformResult.success(templateService.list(query));
    }

    /**
     * 查询当前账号门店的页面样式
     *
     * <p>会员取绑定的默认门店，渠道商取自身门店；未绑定样式编码时沿用历史 DEFAULT 兜底
     * pageType 不传或非 MINE_PAGE 时取已发布首页, 行为与历史一致, 传 MINE_PAGE 取同模板下的个人中心页
     * styleContent 仍为 JSON 字符串</p>
     *
     * <p>主数据 Style，副数据 StoreStyleTemplate（兼容名称、描述及关联编码，无再关联）</p>
     *
     * @param pageType 页面类型, 可选
     * @return 门店页面样式；未找到可用样式时数据为空
     */
    @GetMapping("/getStyle")
    public PlatformResult<StoreStyleAppDetailRes> getStyle(
            @RequestParam(required = false) StoreStyleEnum.PageType pageType) {
        return PlatformResult.success(templateService.getStyle(SecurityUtils.getAccountId(), pageType));
    }

    /**
     * 将个人模板申请为样板店
     *
     * <p>复制模板及全部样式为独立快照，type 为样板店模板、审核状态为 AUDITING；源模板不变</p>
     *
     * @param req 源个人模板 ID 及可选的样板名称、描述
     * @return 待审核的样板模板快照
     */
    @PostMapping("/applyModelShop")
    public PlatformResult<StoreStyleTemplateDTO> applyModelShop(@Valid @RequestBody ApplyModelShopReq req) {
        return PlatformResult.success(templateDomain.applyModelShop(req));
    }

    /**
     * 审核样板店模板
     *
     * <p>仅管理端可操作，结果须为 SUCCESS 或 FAIL；审核不再次复制样式</p>
     *
     * @param req 样板模板 ID、审核结果及审核信息
     * @return 审核成功结果
     */
    @PostMapping("/auditModelShop")
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Void> auditModelShop(@Valid @RequestBody AuditModelShopReq req) {
        templateDomain.auditModelShop(req);
        return PlatformResult.success();
    }

    /**
     * 样板店模板分页
     *
     * <p>NO 默认强制查询当前创建人的模板；YES 对普通用户仅返回审核通过且启用的样板模板</p>
     *
     * <p>主数据 StoreStyleTemplate，副数据 Style（模板内样式集合，无再关联）</p>
     *
     * @param query 模板筛选与分页条件，type 传样板店模板
     * @return 模板分页，含每个模板的简易 styleList（id、styleCode、name、pageType）
     */
    @PostMapping("/queryModelShopPage")
    public PlatformResult<Page<StoreStyleTemplateRes>> modelShopPage(@RequestBody StoreStyleTemplateQuery query) {
        query.setIsModelShop(CommonEnum.YesOrNo.YES);
        return PlatformResult.success(templateDomain.page(query));
    }
}

