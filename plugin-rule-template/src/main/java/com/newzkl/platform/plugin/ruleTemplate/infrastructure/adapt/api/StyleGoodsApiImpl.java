package com.newzkl.platform.plugin.ruleTemplate.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.StyleGoodsApi;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 样式选品出站端口实现
 */
@Component
@RequiredArgsConstructor
public class StyleGoodsApiImpl implements StyleGoodsApi {
    /**
     * 门店商品业务服务
     */
    @RpcReference
    private StoreGoodsFacade storeGoodsFacade;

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
