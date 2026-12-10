package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.req.StoreReq;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketStoreApi;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketStorePageQuery;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketStoreRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 数字门店出站端口实现
 *
 * <p>单模块插件按规范直接引用门店域, 门店存在性以门店域为准, 应用市场不镜像门店状态</p>
 *
 * @author noah
 */
@Service("appMarketStoreApi")
@RequiredArgsConstructor
public class AppMarketStoreApiImpl implements AppMarketStoreApi {

    /**
     * 门店默认名称, 与门店域开店默认口径一致
     */
    private static final String DEFAULT_STORE_NAME = "主营门店";

    /**
     * 门店默认LOGO, 与门店域开店默认口径一致
     */
    private static final String DEFAULT_STORE_LOGO = "https://zztp.zzxyg88.com/stores/storeLogo.png";

    private final StoreDomain storeDomain;

    /**
     * 判断渠道商是否已开通门店
     *
     * @param channelId 渠道商账号ID
     * @return 已有门店返回 true
     */
    @Override
    public boolean storeExists(Long channelId) {
        if (channelId == null) {
            return false;
        }
        return storeDomain.getStoreByChannelId(channelId) != null;
    }

    /**
     * 查询门店归属账号
     *
     * @param storeId 门店主键
     * @return 门店归属账号ID, 门店不存在或无归属返回 null
     */
    @Override
    public Long storeOwnerId(Long storeId) {
        if (storeId == null) {
            return null;
        }
        StoreDTO store = storeDomain.store(storeId);
        return store == null ? null : store.getChannelId();
    }

    /**
     * 为渠道商开通门店
     *
     * @param channelId 渠道商账号ID
     * @param storeName 门店名称, 可空取默认名
     * @return 开通成功返回 true
     */
    @Override
    public boolean openStore(Long channelId, String storeName) {
        StoreReq storeReq = new StoreReq();
        storeReq.setId(channelId);
        storeReq.setChannelId(channelId);
        storeReq.setName(StrUtil.blankToDefault(storeName, DEFAULT_STORE_NAME));
        storeReq.setLogo(DEFAULT_STORE_LOGO);
        return storeDomain.storeSave(storeReq) > 0;
    }

    /**
     * 门店分页查询
     *
     * <p>分页参数沿用统一分页基类口径, 由调用方传入; 缺省不分页</p>
     *
     * @param query 名称与分页入参
     * @return 门店分页
     */
    @Override
    public Page<AppMarketStoreRes> pageStores(AppMarketStorePageQuery query) {
        StoreQuery storeQuery = new StoreQuery();
        storeQuery.setName(query.getName());
        storeQuery.setPageNo(query.getPageNo());
        storeQuery.setPageSize(query.getPageSize());
        return TransferUtils.transferPage(storeDomain.storePage(storeQuery), AppMarketStoreRes.class);
    }

    /**
     * 批量查询存在的门店ID
     *
     * <p>逐门店按主键查询, 不走分页富化 (粉丝数/销量), 避免保存事务内触发逐行外部查询</p>
     *
     * @param storeIds 门店ID列表
     * @return 实际存在的门店ID集合, 空入参返回空集合
     */
    @Override
    public Set<Long> existingStoreIds(List<Long> storeIds) {
        if (CollUtil.isEmpty(storeIds)) {
            return Set.of();
        }
        Set<Long> existing = new LinkedHashSet<>();
        for (Long storeId : storeIds) {
            if (storeId != null && storeDomain.store(storeId) != null) {
                existing.add(storeId);
            }
        }
        return existing;
    }
}
