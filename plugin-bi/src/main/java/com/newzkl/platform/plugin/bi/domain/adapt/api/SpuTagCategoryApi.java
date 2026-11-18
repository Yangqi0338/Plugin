package com.newzkl.platform.plugin.bi.domain.adapt.api;

import java.util.Collection;
import java.util.Map;

/**
 * SPU 类目出站端口
 */
public interface SpuTagCategoryApi {
    /**
     * 批量读取 SPU 当前类目
     *
     * @param spuIds 平台商品主键
     * @return 商品主键到类目主键的映射, 查无返回空映射
     */
    Map<Long, Long> categoryBySpuIds(Collection<Long> spuIds);
}
