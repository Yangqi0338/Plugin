package com.newzkl.platform.plugin.blockchain.domain.impl;

import com.newzkl.platform.plugin.blockchain.domain.BlockchainConfigDomain;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.BlockchainConfigApi;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 区块链配置领域服务实现
 */
@Service
@RequiredArgsConstructor
public class BlockchainConfigDomainImpl implements BlockchainConfigDomain {

    private final BlockchainConfigApi blockchainConfigApi;

    @Override
    public BlockchainConfigVO queryConfig() {
        return blockchainConfigApi.queryConfig();
    }


    @Override
    public void saveConfig(BlockchainConfigVO configVO) {
        configVO.defaultNullSwitches();
        blockchainConfigApi.saveConfig(configVO);
    }
}
