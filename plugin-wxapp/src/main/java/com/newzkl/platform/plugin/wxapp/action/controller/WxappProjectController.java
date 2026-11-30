package com.newzkl.platform.plugin.wxapp.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.service.ProjectDomain;
import com.newzkl.platform.base.biz.content.model.query.ProjectQuery;
import com.newzkl.platform.base.biz.content.model.res.ProjectRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序项目接口
 */
@RestController
@RequestMapping("/wxapi/project")
@RequiredArgsConstructor
public class WxappProjectController {

    private final ProjectDomain projectDomain;

    /**
     * 项目详情
     *
     * @param id 主键
     * @return 项目详情
     */
    @GetMapping("/{id}")
    public PlatformResult<ProjectRes> detail(@PathVariable Long id) {
        return PlatformResult.success(projectDomain.detail(id));
    }

    /**
     * 查询项目分页
     *
     * @param query 查询条件
     * @return 项目分页
     */
    @PostMapping("/queryPage")
    public PlatformResult<Page<ProjectRes>> queryPage(@RequestBody ProjectQuery query) {
        return PlatformResult.success(projectDomain.queryPage(query));
    }
}
