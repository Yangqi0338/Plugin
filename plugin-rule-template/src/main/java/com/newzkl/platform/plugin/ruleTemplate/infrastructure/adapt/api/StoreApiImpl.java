package com.newzkl.platform.plugin.ruleTemplate.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.store.facade.StoreFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreInfoRpcVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.StoreApi;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.StoreBinding;
import org.springframework.stereotype.Component;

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
     * {@inheritDoc}
     */
    @Override
    public StoreBinding storeById(Long storeId) {
        return binding(storeFacade.storeById(storeId));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public StoreBinding storeByChannelId(Long channelId) {
        return binding(storeFacade.storeByChannelId(channelId));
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
     * 提取门店与已发布样式的绑定信息
     *
     * @param store 门店信息
     * @return 门店绑定信息，门店不存在时返回null
     */
    private StoreBinding binding(StoreInfoRpcVO store) {
        if (store == null) {
            return null;
        }

        return new StoreBinding(store.getId(), store.getStyleCode());
    }
}
