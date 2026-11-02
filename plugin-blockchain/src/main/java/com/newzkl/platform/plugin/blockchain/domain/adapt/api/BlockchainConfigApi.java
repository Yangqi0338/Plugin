package com.newzkl.platform.plugin.blockchain.domain.adapt.api;

import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;

/**
 * 区块链配置出站端口 (plugin-blockchain → biz-sys)
 *
 */
public interface BlockchainConfigApi {

    /**
     * 查询区块链配置 (恒非 null, 未配置/解析失败兜底开关全 false + 价格 0)
     */
    BlockchainConfigVO queryConfig();

    /**
     * 保存区块链配置 (整体覆盖写)
     */
    void saveConfig(BlockchainConfigVO configVO);
}
