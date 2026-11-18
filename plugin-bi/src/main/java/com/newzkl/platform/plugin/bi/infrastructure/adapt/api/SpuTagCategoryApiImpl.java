package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SpuTagCategoryApi;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * {@link SpuTagCategoryApi} 出站实现
 */
@Component
@RequiredArgsConstructor
public class SpuTagCategoryApiImpl implements SpuTagCategoryApi {
    /**
     * 单次 IN 查询的商品上限
     */
    private static final int QUERY_CHUNK_SIZE = 500;

    private final SpuRepository spuRepository;

    @Override
    public Map<Long, Long> categoryBySpuIds(Collection<Long> spuIds) {
        if (CollUtil.isEmpty(spuIds)) {
            return Map.of();
        }
        List<Long> ids = spuIds.stream().filter(Objects::nonNull).distinct().toList();
        Map<Long, Long> categoryBySpu = new HashMap<>(ids.size());
        for (int from = 0; from < ids.size(); from += QUERY_CHUNK_SIZE) {
            int to = Math.min(from + QUERY_CHUNK_SIZE, ids.size());
            SpuQuery query = new SpuQuery();
            query.setIdList(ids.subList(from, to));
            for (SpuDTO spu : spuRepository.listSelect(query)) {
                if (spu.getId() != null && spu.getCategoryId() != null) {
                    categoryBySpu.putIfAbsent(spu.getId(), spu.getCategoryId());
                }
            }
        }
        return categoryBySpu;
    }
}
