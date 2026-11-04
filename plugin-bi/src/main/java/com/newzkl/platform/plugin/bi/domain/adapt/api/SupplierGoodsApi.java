package com.newzkl.platform.plugin.bi.domain.adapt.api;

import com.newzkl.platform.plugin.bi.model.dto.SupplierSpuBrief;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 供应商商品查询端口
 */
public interface SupplierGoodsApi {

    /**
     * 统计供应商待审核商品数量
     *
     * @param accountId 非空供应商账号
     * @return 待审核商品数量
     */
    long countPendingAudit(Long accountId);

    /**
     * 按 SPU 主键批量回查商品名称
     *
     * @param spuIds SPU 主键集合
     * @return spuId → 商品名称; 未命中的主键不含键
     */
    Map<Long, String> spuNames(List<Long> spuIds);

    /**
     * 按 SPU 主键批量回查名称与主图
     *
     * @param spuIds SPU 主键集合
     * @return spuId → 商品展示快照; 未命中的主键不含键
     */
    Map<Long, SupplierSpuBrief> spuBriefs(List<Long> spuIds);
}
