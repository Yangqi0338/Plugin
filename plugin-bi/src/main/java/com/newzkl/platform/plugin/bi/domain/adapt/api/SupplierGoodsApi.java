package com.newzkl.platform.plugin.bi.domain.adapt.api;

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
}
