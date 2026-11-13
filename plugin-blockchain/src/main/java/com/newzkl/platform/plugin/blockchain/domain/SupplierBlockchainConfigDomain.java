package com.newzkl.platform.plugin.blockchain.domain;

import com.newzkl.platform.plugin.blockchain.facade.model.SupplierConfigItemVO;
import com.newzkl.platform.plugin.blockchain.facade.model.SupplierConfigVO;

import java.util.List;

/**
 * 供应商区块链配置领域服务
 *
 * <p>供应商端上链开关的存取与平台配置合并显示; 实际上链调度/扣次接入另起任务</p>
 */
public interface SupplierBlockchainConfigDomain {

    /**
     * 查询供应商区块链配置 (合并平台配置, 仅平台开启的场景出现在列表中)
     */
    List<SupplierConfigItemVO> querySupplierConfig(Long supplierId);

    /**
     * 保存供应商区块链配置
     */
    void saveSupplierConfig(Long supplierId, SupplierConfigVO configVO);
}
