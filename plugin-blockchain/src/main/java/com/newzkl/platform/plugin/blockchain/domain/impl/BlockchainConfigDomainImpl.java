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

    /**
     * 上链价格上限 (9999999 分 = 99999.99 元)
     */
    private static final long MAX_CHAIN_PRICE = 9999999L;

    private final BlockchainConfigApi blockchainConfigApi;

    @Override
    public BlockchainConfigVO queryConfig() {
        return blockchainConfigApi.queryConfig();
    }

    @Override
    public void saveConfig(BlockchainConfigVO configVO) {
        // 开关缺省落 false, 保证 dict JSON 字段完整、无 null 歧义
        if (configVO.getSpuAudit() == null) {
            configVO.setSpuAudit(false);
        }
        if (configVO.getOrderPay() == null) {
            configVO.setOrderPay(false);
        }
        if (configVO.getLogisticsDelivery() == null) {
            configVO.setLogisticsDelivery(false);
        }
        Long chainPrice = configVO.getChainPrice();
        if (chainPrice == null || chainPrice < 0 || chainPrice > MAX_CHAIN_PRICE) {
            ThrowsException.exception(BaseErrorCode.PARAM, "上链价格超出范围");
        }
        blockchainConfigApi.saveConfig(configVO);
    }
}
