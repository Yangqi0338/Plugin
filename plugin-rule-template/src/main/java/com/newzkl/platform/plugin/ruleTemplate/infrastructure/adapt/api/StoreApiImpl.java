package com.newzkl.platform.plugin.ruleTemplate.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.store.facade.StoreFacade;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.ChannelGoodsRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.DefaultStoreRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.ModelShopSyncRpcReq;
import com.newzkl.platform.base.biz.store.facade.model.StoreChannelRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreGoodsIdsRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreInfoRpcVO;
import com.newzkl.platform.base.biz.store.facade.model.StoreRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreStyleCodeRpcReq;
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
        return storeFacade.storeById(StoreRpcQuery.of(storeId));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public StoreInfoRpcVO storeByChannelId(Long channelId) {
        return storeFacade.storeByChannelId(StoreChannelRpcQuery.of(channelId));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Long defaultStoreId(Long accountId) {
        if(accountId==null){
            return null;
        }
        return storeFacade.defaultStoreId(DefaultStoreRpcQuery.of(accountId));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void updateStyleCode(Long storeId, String styleCode) {
        storeFacade.updateStyleCode(StoreStyleCodeRpcReq.of(storeId, styleCode));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Long> spuIdsByGoodsIds(Long channelId, List<Long> goodsIds) {
        return storeGoodsFacade.querySpuIdsByGoodsIds(StoreGoodsIdsRpcQuery.of(channelId, goodsIds));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void syncStoreGoods(Long sourceChannelId, Long channelId, List<Long> spuIds) {
        storeGoodsFacade.syncModelShopGoods(ModelShopSyncRpcReq.of(sourceChannelId, channelId, spuIds));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void shelfGoods(Long channelId, List<Long> spuIds) {
        if (channelId == null || CollUtil.isEmpty(spuIds)) {
            return;
        }
        List<Long> pending = storeGoodsFacade.filterNotDistributedGoodsIds(ChannelGoodsRpcQuery.of(channelId, spuIds));
        if (!pending.isEmpty()) {
            storeGoodsFacade.selectStyleGoods(ChannelGoodsRpcQuery.of(channelId, pending));
        }
    }
}

