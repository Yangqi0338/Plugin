package com.newzkl.platform.plugin.ruleTemplate.application.service.impl;

import com.newzkl.platform.base.biz.store.domain.adapt.spi.StoreStyleSpi;
import com.newzkl.platform.base.biz.store.model.store.entity.StoreStyleInfo;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StoreStyleDomain;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 门店样式 SPI 实现(实现 biz-store 契约, Base 侧经 SPI 触样式)
 */
@Service
@RequiredArgsConstructor
public class StoreStyleSpiImpl implements StoreStyleSpi {

    private final StoreStyleDomain storeStyleDomain;

    @Override
    public StoreStyleInfo selectByCode(String styleCode) {
        return TransferUtils.transfer(storeStyleDomain.getByStyleCode(styleCode), StoreStyleInfo.class);
    }
}
