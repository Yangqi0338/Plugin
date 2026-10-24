package com.newzkl.platform.plugin.blockchain.domain;

import com.newzkl.platform.plugin.blockchain.facade.model.SupplierConfigItemVO;
import com.newzkl.platform.plugin.blockchain.facade.model.SupplierConfigVO;

import java.util.List;

/**
 * 供应商区块链配置领域服务
 *
 * <p>供应商端上链开关的存取与平台配置合并显示; 实际上链调度/扣费接入另起任务</p>
 */
public interface SupplierBlockchainConfigDomain {

    /**
     * 查询供应商区块链配置 (合并平台配置)
     *
     * <p>仅平台开启的场景出现在列表中, 平台关闭的场景直接不返回</p>
     *
     * @param supplierId 供应商账号ID
     * @return 配置项列表; 每项 = 场景 key + 供应商开关 (未配置 false) + 上链价格
     */
    List<SupplierConfigItemVO> querySupplierConfig(Long supplierId);

    /**
     * 保存供应商区块链配置
     *
     * @param supplierId 供应商账号ID
     * @param configVO   配置 (开关三字段)
     */
    void saveSupplierConfig(Long supplierId, SupplierConfigVO configVO);
}
