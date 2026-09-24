package com.newzkl.platform.plugin.ruleTemplate.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.AppPageDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.AppPageQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.AppPageReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.AppPageRes;

/**
 * 小程序页面路由领域服务
 *
 * @author KC
 */
public interface AppPageDomain {

    /**
     * 分页查询
     */
    Page<AppPageRes> page(AppPageQuery query);

    /**
     * 详情
     */
    AppPageDTO detail(Long id);

    /**
     * 新增
     */
    void create(AppPageReq req);

    /**
     * 修改
     */
    void update(AppPageReq req);

    /**
     * 删除
     */
    void delete(Long id);
}
