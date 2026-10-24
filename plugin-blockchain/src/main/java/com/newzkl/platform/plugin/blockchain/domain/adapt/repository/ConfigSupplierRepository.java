package com.newzkl.platform.plugin.blockchain.domain.adapt.repository;

import com.newzkl.platform.plugin.blockchain.infrastructure.entity.ConfigSupplierDO;

/**
 * 供应商区块链配置仓储端口
 *
 * <p>一行一供应商; 实现落 infrastructure {@code adapt/repository}</p>
 */
public interface ConfigSupplierRepository {

    /**
     * 按供应商查询配置
     *
     * @param supplierId 供应商账号ID
     * @return 配置行; 未配置过返回 null
     */
    ConfigSupplierDO queryBySupplierId(Long supplierId);

    /**
     * 保存供应商配置 (存在则整行覆盖, 不存在则新增)
     *
     * @param configSupplierDO 配置行 (含 supplierId)
     */
    void save(ConfigSupplierDO configSupplierDO);
}
