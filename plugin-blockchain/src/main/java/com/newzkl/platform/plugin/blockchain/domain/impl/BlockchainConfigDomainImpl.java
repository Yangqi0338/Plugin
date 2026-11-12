package com.newzkl.platform.plugin.blockchain.domain.impl;

import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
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

    private static final long MAX_CHAIN_PRICE = 9999999L;

    private final BlockchainConfigApi blockchainConfigApi;

    @Override
    public BlockchainConfigVO queryConfig() {
        return blockchainConfigApi.queryConfig();
    }


    @Override
    public void saveConfig(BlockchainConfigVO configVO) {
        configVO.defaultNullSwitches();
        Long chainPrice = configVO.getChainPrice();
        ThrowsException.isTrue(chainPrice == null || chainPrice < 0 || chainPrice > MAX_CHAIN_PRICE, BaseErrorCode.PARAM, "上链价格超出范围");
        blockchainConfigApi.saveConfig(configVO);
    }
}
