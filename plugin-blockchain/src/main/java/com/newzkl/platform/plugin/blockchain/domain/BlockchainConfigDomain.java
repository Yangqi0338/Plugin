package com.newzkl.platform.plugin.blockchain.domain;

import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;

/**
 * 区块链配置领域服务
 */
public interface BlockchainConfigDomain {

    /**
     * 查询区块链配置
     *
     * @return 配置, 恒非 null
     */
    BlockchainConfigVO queryConfig();

    /**
     * 保存区块链配置
     *
     * @param configVO 配置 (整体覆盖写)
     */
    void saveConfig(BlockchainConfigVO configVO);
}
