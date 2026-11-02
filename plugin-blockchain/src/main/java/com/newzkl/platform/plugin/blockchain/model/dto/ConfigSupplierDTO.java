package com.newzkl.platform.plugin.blockchain.model.dto;

import lombok.Builder;
import lombok.Data;

import java.io.Serializable;

/**
 * 供应商区块链配置行 DTO
 *
 * <p>config_supplier 行的收发载体, blockchainConfig 为整体 JSON 字符串
 * (形状同 BlockchainConfigVO 开关三字段), 解析收敛在仓储实现</p>
 */
@Data
@Builder
public class ConfigSupplierDTO implements Serializable {

    /**
     * 供应商 id
     */
    private Long supplierId;

    /**
     * 区块链上链开关配置 JSON 字符串
     */
    private String blockchainConfig;
}
