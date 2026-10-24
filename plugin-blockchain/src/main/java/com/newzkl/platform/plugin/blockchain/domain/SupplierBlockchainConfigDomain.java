package com.newzkl.platform.plugin.blockchain.domain;

import com.newzkl.platform.plugin.blockchain.facade.model.SupplierBlockchainConfigVO;

/**
 * 供应商区块链配置领域服务
 *
 * <p>供应商端上链开关的存取与平台配置合并显示; 实际上链调度/扣费接入另起任务</p>
 */
public interface SupplierBlockchainConfigDomain {

    /**
     * 查询供应商区块链配置 (合并平台配置)
     *
     * @param supplierId 供应商账号ID
     * @return 配置; 平台未开启的场景字段为 null (前端不显示), 平台开启未配置 = false
     */
    SupplierBlockchainConfigVO querySupplierConfig(Long supplierId);

    /**
     * 保存供应商区块链配置
     *
     * @param supplierId 供应商账号ID
     * @param configVO   配置 (开关三字段)
     */
    void saveSupplierConfig(Long supplierId, SupplierBlockchainConfigVO configVO);
}
