package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.plugin.bi.domain.adapt.api.StoreContextApi;
import com.newzkl.platform.plugin.bi.model.dto.StoreBrief;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 门店上下文出站端口实现
 *
 * <p>直查门店域, 解析渠道商名下门店与平台门店总量(当前值直查)</p>
 */
@Component
@RequiredArgsConstructor
public class StoreContextApiImpl implements StoreContextApi {

    private final StoreDomain storeDomain;

    @Override
    public List<StoreBrief> listByChannel(Long accountId) {
        return storeDomain.storeListByChannel(accountId).stream()
                .map(store -> StoreBrief.builder()
                        .storeId(store.getId())
                        .storeName(store.getName())
                        .build())
                .toList();
    }

    @Override
    public long countAll() {
        return storeDomain.storeCount();
    }

    @Override
    public Long channelId(Long storeId) {
        StoreDTO store = storeDomain.store(storeId);
        return store == null ? null : store.getChannelId();
    }
}
