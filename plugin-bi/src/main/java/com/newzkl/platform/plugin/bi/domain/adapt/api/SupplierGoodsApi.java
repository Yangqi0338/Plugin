package com.newzkl.platform.plugin.bi.domain.adapt.api;

import com.newzkl.platform.plugin.bi.model.dto.SupplierSpuBrief;

import java.util.List;
import java.util.Map;

/**
 * 供应商商品查询端口
 */
public interface SupplierGoodsApi {


    /**
     * 按 SPU 主键批量回查名称与主图
     *
     * @param spuIds SPU 主键集合
     * @return spuId → 商品展示快照; 未命中的主键不含键
     */
    Map<Long, SupplierSpuBrief> spuBriefs(List<Long> spuIds);

    /**
     * 查询 SPU 归属供应商账号
     *
     * @param spuId SPU 主键
     * @return 供应商账号; SPU 不存在或无归属返回 null
     */
    Long supplierId(Long spuId);
}
