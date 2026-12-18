package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;
import com.newzkl.platform.plugin.bi.domain.adapt.api.StoreContextApi;
import com.newzkl.platform.plugin.bi.model.dto.StoreBrief;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 门店上下文出站端口实现
 *
 * <p>直查门店域, 解析渠道商名下门店、平台门店总量(当前值直查)与管理端门店分页;
 * 门店分页复用 biz-store 管理端既有 storePage 出站口</p>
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

    @Override
    public Page<StoreBrief> pageStores(String nameKeyword, long pageNum, long pageSize) {
        StoreQuery query = new StoreQuery();
        query.setName(nameKeyword);
        query.setPageNo((int) Math.max(1L, pageNum));
        query.setPageSize((int) Math.max(1L, pageSize));
        Page<StoreRes> page = storeDomain.storePage(query);
        List<StoreBrief> stores = page.getRecords().stream()
                .filter(Objects::nonNull)
                .map(store -> StoreBrief.builder()
                        .storeId(store.getId())
                        .storeName(store.getName())
                        .build())
                .toList();
        Page<StoreBrief> res = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        res.setRecords(stores);
        return res;
    }
}
