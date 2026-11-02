package com.newzkl.platform.plugin.blockchain.domain.adapt.repository;

import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;

/**
 * 供应商区块链配置仓储端口
 *
 * <p>一行一供应商, 行内 JSON 与 {@link BlockchainConfigVO} 互转在本端口内完成;
 * 实现落 infrastructure {@code adapt/repository}</p>
 */
public interface ConfigSupplierRepository {

    /**
     * 按供应商查询区块链开关配置 (未配置/解析失败按全关兜底, 永不返回 null)
     */
    BlockchainConfigVO querySupplierConfig(Long supplierId);

    /**
     * 保存供应商配置 (存在则整行覆盖, 不存在则新增; 价格归平台管只落开关字段)
     */
    void save(Long supplierId, BlockchainConfigVO configVO);
}
