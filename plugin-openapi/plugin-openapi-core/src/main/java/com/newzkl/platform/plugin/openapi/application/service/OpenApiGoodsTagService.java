package com.newzkl.platform.plugin.openapi.application.service;

import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import com.newzkl.platform.base.common.ddd.model.vo.SpuTagsVO;
import com.newzkl.platform.plugin.openapi.domain.adapt.api.GoodsTagApi;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 开放平台商品标签批量组装
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class OpenApiGoodsTagService {
    private final GoodsTagApi api;

    /**
     * 补充当前账号可见的标签
     * @param items 已通过原业务范围校验的商品
     * @param accountId 已验签账号
     * @param id 商品主键读取
     * @param setter 标签视图写入
     * @param <T> 商品响应类型
     * @return 原商品集合
     */
    public <T> List<T> fill(List<T> items, Long accountId,
                            Function<T, Long> id, BiConsumer<T, List<DisplayTagVO>> setter) {
        if (items == null || items.isEmpty()) {
            return items;
        }
        items.stream().filter(Objects::nonNull).forEach(item -> setter.accept(item, List.of()));
        List<Long> ids = items.stream().filter(Objects::nonNull).map(id)
                .filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return items;
        }
        try {
            Map<Long, List<DisplayTagVO>> tags = api.current(accountId, ids).stream()
                    .collect(Collectors.toMap(SpuTagsVO::spuId, SpuTagsVO::tags));
            items.stream().filter(Objects::nonNull)
                    .forEach(item -> setter.accept(item, tags.getOrDefault(id.apply(item), List.of())));
        } catch (RuntimeException exception) {
            log.error("开放平台商品标签读取失败 accountId={} spuIds={}", accountId, ids, exception);
        }
        return items;
    }
}
