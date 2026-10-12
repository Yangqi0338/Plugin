package com.newzkl.platform.plugin.ruleTemplate.action;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.req.CodeCommand;
import com.newzkl.platform.base.common.core.model.check.UpdateCommand;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StyleDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StyleReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StyleRes;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 样式管理控制器
 *
 * <p>管理模板内的样式内容、默认首页</p>
 *
 * @author KC
 */
@RestController
@RequestMapping("/style")
@RequiredArgsConstructor
@FuncPermission("门店样式")
public class StyleController {
    /**
     * 样式业务规则
     */
    private final StyleDomain styleDomain;

    /**
     * 分页查询当前账号的样式
     *
     * <p>主数据 Style（无副数据）</p>
     *
     * @param query 样式筛选与分页条件，可按模板、页面类型及状态筛选
     * @return 当前账号的样式分页
     */
    @PostMapping("/storeStylePage")
    public PlatformResult<Page<StyleRes>> page(@Validated @RequestBody StyleQuery query) {
        return PlatformResult.success(styleDomain.page(query));
    }

    /**
     * 在当前账号的普通模板内创建样式
     *
     * <p>生成独立样式编码并加入模板的样式列表；创建阶段不执行选品</p>
     *
     * @param req 样式名称、所属模板、页面类型及内容
     * @return 创建后的样式，含生成的 ID 与样式编码
     */
    @PostMapping("/create")
    @FuncPermission("新增门店样式")
    public PlatformResult<StyleDTO> create(@Validated @RequestBody StyleReq req) {
        return PlatformResult.success(styleDomain.create(req));
    }

    /**
     * 按编码保存当前账号的样式
     *
     * <p>保存按商品列表选品，过滤已铺货商品后扣位并铺货</p>
     *
     * @param req 样式编码、待修改内容、商品列表
     * @return 保存成功结果
     */
    @PostMapping("/updateByCode")
    @FuncPermission("修改门店样式")
    public PlatformResult<Void> save(@Validated(UpdateCommand.class) @RequestBody StyleReq req) {
        styleDomain.updateByCode(req);
        return PlatformResult.success();
    }

    /**
     * 查询当前账号拥有的样式详情
     *
     * <p>主数据 Style（无副数据）</p>
     *
     * @param storeStyleCode 样式编码，沿用历史参数名
     * @return 样式详情
     */
    @GetMapping("/getByStyleCode")
    public PlatformResult<StyleDTO> getByStyleCode(@RequestParam String storeStyleCode) {
        return PlatformResult.success(styleDomain.requireOwned(storeStyleCode));
    }

    /**
     * 删除样式并从所属模板的样式列表移除
     *
     * <p>仅可删除当前账号的样式；模板绑定的默认首页不可删除</p>
     *
     * @param command 待删除样式编码，支持 code 或 codeList 首项
     * @return 删除成功结果
     */
    @PostMapping("/delete")
    @FuncPermission("删除门店样式")
    public PlatformResult<Void> delete(@RequestBody CodeCommand command) {
        styleDomain.delete(command.getCode());
        return PlatformResult.success();
    }

    /**
     * 将 HOME_PAGE 样式设为所属模板的默认首页
     *
     * <p>更新模板绑定的首页编码，原首页若为 ACTIVE 则降为 ENABLE；此操作不发布至门店</p>
     *
     * @param command 新默认首页编码，支持 code 或 codeList 首项
     * @return 设置成功结果
     */
    @PostMapping("/setHomeStyle")
    @FuncPermission("设置默认门店样式")
    public PlatformResult<Void> setHomeStyle(@RequestBody CodeCommand command) {
        styleDomain.setHomeStyle(command.getCode());
        return PlatformResult.success();
    }

}
