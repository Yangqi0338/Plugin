package com.newzkl.platform.plugin.appmarket.domain.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketStorePageQuery;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketStoreRes;

import java.util.List;
import java.util.Set;

/**
 * 数字门店出站端口
 *
 * <p>门店存在性以门店域为准, 应用市场不镜像门店状态</p>
 *
 * @author noah
 */
public interface AppMarketStoreApi {

    /**
     * 判断渠道商是否已开通门店
     *
     * @param channelId 渠道商账号ID
     * @return 已有门店返回 true
     */
    boolean storeExists(Long channelId);

    /**
     * 查询门店归属账号
     *
     * @param storeId 门店主键
     * @return 门店归属账号ID, 门店不存在或无归属返回 null
     */
    Long storeOwnerId(Long storeId);

    /**
     * 为渠道商开通门店
     *
     * @param channelId 渠道商账号ID
     * @param storeName 门店名称, 可空取默认名
     * @return 开通成功返回 true
     */
    boolean openStore(Long channelId, String storeName);

    /**
     * 门店分页查询
     *
     * @param query 名称与分页入参
     * @return 门店分页
     */
    Page<AppMarketStoreRes> pageStores(AppMarketStorePageQuery query);

    /**
     * 批量查询存在的门店ID
     *
     * @param storeIds 门店ID列表
     * @return 实际存在的门店ID集合, 空入参返回空集合
     */
    Set<Long> existingStoreIds(List<Long> storeIds);
}
