package com.newzkl.platform.plugin.appmarket.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDetailConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppListDTO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketAppQuery;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketStorePageQuery;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketStoreRes;

import java.time.LocalDateTime;

/**
 * 应用市场应用领域服务
 *
 * @author noah
 */
public interface AppMarketAppDomain {

    /**
     * 创建应用
     *
     * @param appTypeCode  应用类型编码
     * @param name         应用名称
     * @param description  应用说明, 可空
     * @param statusCode   状态编码, 为空默认启用
     * @param effectiveTime 生效时间
     * @param detailConfig 应用详细配置
     * @return 新应用ID
     */
    Long create(Integer appTypeCode, String name, String description, Integer statusCode,
                LocalDateTime effectiveTime, AppMarketAppDetailConfig detailConfig);

    /**
     * 更新应用
     *
     * @param id           应用ID
     * @param appTypeCode  应用类型编码, 传入时必须与原值一致
     * @param name         应用名称
     * @param description  应用说明, 可空
     * @param statusCode   状态编码, 为空沿用原状态
     * @param effectiveTime 生效时间
     * @param detailConfig 应用详细配置, 整体替换
     */
    void update(Long id, Integer appTypeCode, String name, String description, Integer statusCode,
                LocalDateTime effectiveTime, AppMarketAppDetailConfig detailConfig);

    /**
     * 分页查询应用
     *
     * @param query 查询条件
     * @return 应用摘要分页
     */
    Page<AppMarketAppListDTO> page(AppMarketAppQuery query);

    /**
     * 查询应用详情
     *
     * @param id 应用ID
     * @return 应用详情, 含类型基础配置
     */
    AppMarketAppDTO detail(Long id);

    /**
     * 门店分页查询
     *
     * <p>供应用配置选择门店, 门店数据以门店域为准</p>
     *
     * @param query 名称与分页入参
     * @return 门店分页
     */
    Page<AppMarketStoreRes> pageStores(AppMarketStorePageQuery query);
}
