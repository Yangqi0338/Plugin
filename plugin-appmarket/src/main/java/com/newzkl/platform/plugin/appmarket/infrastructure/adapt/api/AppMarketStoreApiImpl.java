package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.store.facade.StoreFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreChannelRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreInfoRpcVO;
import com.newzkl.platform.base.biz.store.facade.model.StoreRegisterReq;
import com.newzkl.platform.base.biz.store.facade.model.StoreRpcQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketStoreApi;
import org.springframework.stereotype.Service;

/**
 * 数字门店出站端口实现
 *
 * @author noah
 */
@Service("appMarketStoreApi")
public class AppMarketStoreApiImpl implements AppMarketStoreApi {

    @RpcReference
    private StoreFacade storeFacade;

    /**
     * 判断渠道商是否已开通门店
     *
     * @param channelId 渠道商账号ID
     * @return 已有门店返回 true
     */
    @Override
    public boolean storeExists(Long channelId) {
        return storeFacade.storeByChannelId(StoreChannelRpcQuery.of(channelId)) != null;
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
        StoreInfoRpcVO store = storeFacade.storeById(StoreRpcQuery.of(storeId));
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
        StoreRegisterReq req = new StoreRegisterReq(channelId);
        req.setStoreName(storeName);
        return storeFacade.openStore(req);
    }
}
