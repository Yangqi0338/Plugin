package com.newzkl.platform.plugin.ruleTemplate.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.store.facade.StoreFacade;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreInfoRpcVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.StoreApi;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 门店样式绑定出站端口实现
 */
@Component
public class StoreApiImpl implements StoreApi {

    /**
     * 门店业务服务
     */
    @RpcReference
    private StoreFacade storeFacade;

    /**
     * 门店商品业务服务
     */
    @RpcReference
    private StoreGoodsFacade storeGoodsFacade;

    /**
     * {@inheritDoc}
     */
    @Override
    public StoreInfoRpcVO store(Long storeId) {
        if (storeId == null) return new StoreInfoRpcVO();
        return storeFacade.storeById(storeId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public StoreInfoRpcVO storeByChannelId(Long channelId) {
        return storeFacade.storeByChannelId(channelId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Long defaultStoreId(Long accountId) {
        return storeFacade.defaultStoreId(accountId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void updateStyleCode(Long storeId, String styleCode) {
        storeFacade.updateStyleCode(storeId, styleCode);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void syncStoreGoods(Long sourceChannelId, Long channelId, List<Long> goodsIds) {
        storeGoodsFacade.syncModelShopGoods(sourceChannelId, channelId, goodsIds);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void shelfGoods(Long channelId, List<Long> goodsIds) {
        List<Long> pending = storeGoodsFacade.filterNotDistributedGoodsIds(channelId, goodsIds);
        if (!pending.isEmpty()) {
            storeGoodsFacade.selectStyleGoods(channelId, pending);
        }
    }
}

