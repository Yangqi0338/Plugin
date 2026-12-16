package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.plugin.bi.domain.adapt.api.MmtHomeScopeApi;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeScope;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * MMT 当前小中台范围适配
 *
 * <p>当前一对一经营库下，范围由本地全部未删除门店及其渠道归属生成</p>
 */
@Component
@RequiredArgsConstructor
public class MmtHomeScopeApiImpl implements MmtHomeScopeApi {

    private final StoreRepository storeRepository;

    @Override
    public MmtHomeScope currentScope() {
        List<StoreDTO> stores = storeRepository.storeList(new StoreQuery());
        if (stores == null) {
            return null;
        }
        Set<Long> storeIds = new LinkedHashSet<>();
        Set<Long> channelIds = new LinkedHashSet<>();
        for (StoreDTO store : stores) {
            if (store == null) {
                continue;
            }
            if (store.getId() != null) {
                storeIds.add(store.getId());
            }
            if (store.getChannelId() != null) {
                channelIds.add(store.getChannelId());
            }
        }
        MmtHomeScope scope = new MmtHomeScope();
        scope.setStoreIds(storeIds);
        scope.setChannelIds(channelIds);
        return scope;
    }
}
