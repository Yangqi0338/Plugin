package com.newzkl.platform.plugin.ruleTemplate.domain.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.AppPageDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.AppPageQuery;

import java.util.List;

/**
 * 小程序页面路由仓储接口
 *
 * @author KC
 */
public interface AppPageRepository {

    /**
     * 分页查询
     */
    Page<AppPageDTO> page(AppPageQuery query);

    /**
     * 根据ID查询
     */
    AppPageDTO getById(Long id);

    /**
     * 新增
     */
    void create(AppPageDTO appPage);

    /**
     * 修改
     */
    void update(AppPageDTO appPage);

    /**
     * 删除
     */
    void deleteById(Long id);

    /**
     * 按 ID 批量查询
     */
    List<AppPageDTO> listByIds(List<Long> ids);
}
