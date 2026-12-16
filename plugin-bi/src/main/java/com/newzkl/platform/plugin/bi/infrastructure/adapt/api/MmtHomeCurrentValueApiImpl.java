package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreAccountRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.plugin.bi.domain.adapt.api.MmtHomeCurrentValueApi;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeScope;
import com.newzkl.platform.plugin.bi.model.dto.MmtSpuBrief;
import com.newzkl.platform.plugin.bi.model.dto.MmtStoreBrief;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * MMT 首页当前值出站端口实现
 */
@Component
@RequiredArgsConstructor
public class MmtHomeCurrentValueApiImpl implements MmtHomeCurrentValueApi {

    private final StoreRepository storeRepository;

    private final StoreGoodsRepository storeGoodsRepository;

    private final StoreAccountRepository storeAccountRepository;

    private final SpuRepository spuRepository;

    @Override
    public int storeCount(MmtHomeScope scope) {
        return scope == null || CollUtil.isEmpty(scope.getStoreIds()) ? 0 : scope.getStoreIds().size();
    }

    @Override
    public Map<Long, MmtSpuBrief> spuBriefs(Collection<Long> spuIds) {
        Map<Long, MmtSpuBrief> result = new HashMap<>();
        if (CollUtil.isEmpty(spuIds)) {
            return result;
        }
        SpuQuery query = new SpuQuery();
        query.setIdList(new ArrayList<>(new HashSet<>(spuIds)));
        query.resetQueryList();
        List<SpuDTO> spus = spuRepository.listSelect(query);
        if (spus == null) {
            return result;
        }
        for (SpuDTO spu : spus) {
            if (spu == null || spu.getId() == null) {
                continue;
            }
            MmtSpuBrief brief = new MmtSpuBrief();
            brief.setSpuId(spu.getId());
            brief.setName(spu.getName());
            brief.setImage(spu.getImg());
            result.put(spu.getId(), brief);
        }
        return result;
    }

    @Override
    public Map<Long, MmtStoreBrief> storeBriefs(Collection<Long> storeIds, Long currentAccountId) {
        Map<Long, MmtStoreBrief> result = new HashMap<>();
        if (CollUtil.isEmpty(storeIds)) {
            return result;
        }
        StoreQuery query = new StoreQuery();
        query.setIdList(new ArrayList<>(new HashSet<>(storeIds)));
        List<StoreDTO> stores = storeRepository.storeList(query);
        if (stores == null) {
            return result;
        }
        for (StoreDTO store : stores) {
            if (store == null || store.getId() == null) {
                continue;
            }
            MmtStoreBrief brief = new MmtStoreBrief();
            brief.setStoreId(store.getId());
            brief.setStoreCode(String.valueOf(store.getId()));
            brief.setName(store.getName());
            brief.setLogo(store.getLogo());
            brief.setSelfOperated(currentAccountId != null && currentAccountId.equals(store.getChannelId()));
            result.put(store.getId(), brief);
        }
        return result;
    }

    @Override
    public Map<Long, Integer> listedGoodsCount(Collection<Long> storeIds) {
        Map<Long, Integer> result = new HashMap<>();
        if (CollUtil.isEmpty(storeIds)) {
            return result;
        }
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setStoreIds(new ArrayList<>(new HashSet<>(storeIds)));
        query.setDataType(StoreGoodsEnum.Type.SPU);
        query.setState(StoreGoodsEnum.State.LISTED);
        List<StoreGoodsDTO> rows = storeGoodsRepository.queryDistributionsList(query);
        if (CollUtil.isEmpty(rows)) {
            return result;
        }
        Map<Long, Set<Long>> spuIdsByStore = new HashMap<>();
        for (StoreGoodsDTO row : rows) {
            if (row == null || row.getStoreId() == null || row.getSpuId() == null) {
                continue;
            }
            spuIdsByStore.computeIfAbsent(row.getStoreId(), key -> new HashSet<>()).add(row.getSpuId());
        }
        spuIdsByStore.forEach((storeId, ids) -> result.put(storeId, ids.size()));
        return result;
    }

    @Override
    public Map<Long, Integer> memberCount(Collection<Long> storeIds) {
        if (CollUtil.isEmpty(storeIds)) {
            return new HashMap<>();
        }
        Map<Long, Integer> counts = storeAccountRepository.storeMemberCount(new ArrayList<>(new HashSet<>(storeIds)));
        return counts == null ? new HashMap<>() : counts;
    }
}
