package com.newzkl.platform.plugin.bi.application.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.plugin.bi.model.dto.StoreBrief;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStoreDTO;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 门店演示值叠加口径判定 (StoreServiceImpl/StoreDatasetServiceImpl 共用单一权威)
 *
 * <p>全量口径(未指定门店)的叠加判定: 渠道商名下门店与选中门店交集非空即叠加同一份演示值(决策 2);
 * 指定门店口径直接由 {@code StoreDisplayDomain#isSelectedStore} 判定, 不经过此处</p>
 *
 * @author noah
 */
final class StoreOverlaySupport {

    private StoreOverlaySupport() {
    }

    /**
     * 名下门店与选中门店交集是否非空
     *
     * @param owned    渠道商名下门店列表, 可为空集合
     * @param selected 选中门店列表, 可为空集合
     * @return 交集非空返回 true, 任一入参为空返回 false
     */
    static boolean ownedIntersectsSelected(List<StoreBrief> owned, List<StoreDisplayStoreDTO> selected) {
        if (CollUtil.isEmpty(owned) || CollUtil.isEmpty(selected)) {
            return false;
        }
        Set<Long> ownedIds = owned.stream()
                .map(StoreBrief::getStoreId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        return selected.stream()
                .map(StoreDisplayStoreDTO::getStoreId)
                .filter(Objects::nonNull)
                .anyMatch(ownedIds::contains);
    }
}
