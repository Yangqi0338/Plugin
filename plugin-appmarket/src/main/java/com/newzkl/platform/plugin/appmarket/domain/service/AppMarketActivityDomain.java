package com.newzkl.platform.plugin.appmarket.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketActivityConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketActivityDTO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketActivityQuery;

/**
 * 应用活动领域服务
 *
 * @author noah
 */
public interface AppMarketActivityDomain {

    /**
     * 创建活动
     *
     * @param appTypeCode  应用类型编码
     * @param name         活动名称
     * @param statusCode   状态编码, 为空默认启用
     * @param detailConfig 通用详细配置, 可空
     * @return 新活动ID
     */
    Long create(Integer appTypeCode, String name, Integer statusCode, AppMarketActivityConfig detailConfig);

    /**
     * 更新活动
     *
     * @param id           活动ID
     * @param appTypeCode  应用类型编码, 传入时必须与原值一致
     * @param name         活动名称
     * @param statusCode   状态编码, 为空沿用原状态
     * @param detailConfig 通用详细配置, 整体替换
     */
    void update(Long id, Integer appTypeCode, String name, Integer statusCode, AppMarketActivityConfig detailConfig);

    /**
     * 分页查询活动
     *
     * @param query 查询条件
     * @return 活动分页
     */
    Page<AppMarketActivityDTO> page(AppMarketActivityQuery query);

    /**
     * 查询活动详情
     *
     * @param id 活动ID
     * @return 活动详情, 含类型基础配置
     */
    AppMarketActivityDTO detail(Long id);
}
