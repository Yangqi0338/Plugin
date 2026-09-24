package com.newzkl.platform.plugin.ruleTemplate.action;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.req.IdCommand;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.AppPageDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.AppPageDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.AppPageQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.AppPageReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.AppPageRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序页面路由控制器
 *
 * <p>定义小程序路由 (名称/前端路由/后端路由/PageType), web 路由由 Permission 定义。</p>
 *
 * @author KC
 */
@RestController
@RequestMapping("/appPage")
@RequiredArgsConstructor
@Slf4j
@FuncPermission("小程序页面路由")
public class AppPageController {

    private final AppPageDomain appPageDomain;

    /**
     * 分页查询
     */
    @PostMapping("/page")
    public PlatformResult<Page<AppPageRes>> page(@Validated @RequestBody AppPageQuery query) {
        return PlatformResult.success(appPageDomain.page(query));
    }

    /**
     * 详情
     */
    @GetMapping("/detail")
    public PlatformResult<AppPageDTO> detail(@RequestParam Long id) {
        return PlatformResult.success(appPageDomain.detail(id));
    }

    /**
     * 新增
     */
    @PostMapping("/create")
    @FuncPermission("新增小程序页面路由")
    public PlatformResult<Void> create(@Validated @RequestBody AppPageReq req) {
        appPageDomain.create(req);
        return PlatformResult.success();
    }

    /**
     * 修改
     */
    @PostMapping("/update")
    @FuncPermission("修改小程序页面路由")
    public PlatformResult<Void> update(@Validated @RequestBody AppPageReq req) {
        appPageDomain.update(req);
        return PlatformResult.success();
    }

    /**
     * 删除
     */
    @PostMapping("/delete")
    @FuncPermission("删除小程序页面路由")
    public PlatformResult<Void> delete(@Validated @RequestBody IdCommand command) {
        appPageDomain.delete(command.getId());
        return PlatformResult.success();
    }
}
