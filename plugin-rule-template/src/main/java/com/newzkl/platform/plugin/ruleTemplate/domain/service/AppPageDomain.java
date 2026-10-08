package com.newzkl.platform.plugin.ruleTemplate.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.AppPageDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.AppPageQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.AppPageReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.AppPageRes;

import java.util.List;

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

    /**
     * 按 ID 批量查询
     */
    List<AppPageDTO> listByIds(List<Long> ids);

    /**
     * 页面与样式关联落地(D7/D9): pageId 空则新建 AppPage(name 兜底 styleName), 非空则改写其 styleCode
     *
     * @return 生效的 AppPage id
     */
    Long saveOrUpdateStyleCode(Long pageId, String styleCode, String styleName);
}
