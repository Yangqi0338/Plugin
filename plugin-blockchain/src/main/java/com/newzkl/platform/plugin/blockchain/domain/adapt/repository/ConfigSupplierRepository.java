package com.newzkl.platform.plugin.blockchain.domain.adapt.repository;

import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import com.newzkl.platform.plugin.blockchain.model.dto.ConfigSupplierDTO;

/**
 * 供应商区块链配置仓储端口
 *
 * <p>一个方法只命中一次持久化 IO, 行存在性判断与写入编排由领域层组合;
 * JSON 解析在本侧收敛, 调用方免重复解析</p>
 */
public interface ConfigSupplierRepository {

    /**
     * 按供应商查询区块链开关配置 (未配置/解析失败按全关兜底, 永不返回 null)
     */
    BlockchainConfigVO querySupplierConfig(Long supplierId);

    /**
     * 按供应商查配置行 (不存在返回 null)
     */
    ConfigSupplierDTO find(Long supplierId);

    /**
     * 新增供应商配置行 (并发撞 supplier_id 唯一索引抛 DuplicateKeyException, 由调用方幂等处理)
     */
    void insert(ConfigSupplierDTO dto);

    /**
     * 按供应商整行覆盖更新配置行 (行存在由调用方保证)
     */
    void update(ConfigSupplierDTO dto);
}
