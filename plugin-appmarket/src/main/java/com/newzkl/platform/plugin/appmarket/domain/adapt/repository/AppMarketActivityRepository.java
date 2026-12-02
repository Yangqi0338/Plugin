package com.newzkl.platform.plugin.appmarket.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketActivityDTO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketActivityQuery;

/**
 * 应用活动仓储
 *
 * @author noah
 */
public interface AppMarketActivityRepository {

    /**
     * 按主键查询活动
     *
     * @param id 活动ID
     * @return 活动, 不存在返回 null
     */
    AppMarketActivityDTO get(Long id);

    /**
     * 新增活动
     *
     * @param activity 活动
     * @return 新记录主键
     */
    Long save(AppMarketActivityDTO activity);

    /**
     * 更新活动
     *
     * @param activity 活动
     * @return 影响行数
     */
    int update(AppMarketActivityDTO activity);

    /**
     * 分页查询活动
     *
     * @param query 查询条件
     * @return 活动分页
     */
    Page<AppMarketActivityDTO> page(AppMarketActivityQuery query);
}
