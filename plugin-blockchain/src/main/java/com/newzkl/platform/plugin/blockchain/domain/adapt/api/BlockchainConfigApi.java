package com.newzkl.platform.plugin.blockchain.domain.adapt.api;

import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;

/**
 * 区块链配置出站端口 (plugin-blockchain → biz-sys)
 *
 * <p>配置整体以 JSON 存 dict 表 {@code BLOCKCHAIN_CONFIG}(1011) 一行;
 * 端口实现落 infrastructure {@code adapt/api} 以 {@code @RpcReference} 调对端
 * {@code IDictFacade}, 单体/微服务可切换</p>
 */
public interface BlockchainConfigApi {

    /**
     * 查询区块链配置
     *
     * @return 配置, 恒非 null (字典未配置/解析失败时兜底: 开关全 false + 价格 0)
     */
    BlockchainConfigVO queryConfig();

    /**
     * 保存区块链配置
     *
     * @param configVO 配置 (整体覆盖写)
     */
    void saveConfig(BlockchainConfigVO configVO);
}
