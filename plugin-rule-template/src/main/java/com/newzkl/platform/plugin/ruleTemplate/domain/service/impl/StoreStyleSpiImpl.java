package com.newzkl.platform.plugin.ruleTemplate.domain.service.impl;

import com.newzkl.platform.base.biz.store.domain.adapt.spi.StoreStyleSpi;
import com.newzkl.platform.base.biz.store.model.store.entity.StoreStyle;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StoreStyleDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class StoreStyleSpiImpl implements StoreStyleSpi {

    @Autowired
    private StoreStyleDomain storeStyleDomain;

    @Override
    public StoreStyle copyStyle(String storeStyle) {
        StoreStyleDTO storeStyleDTO = storeStyleDomain.copyStyle(storeStyle);
        return TransferUtils.transfer(storeStyleDTO, StoreStyle.class);
    }

    @Override
    public StoreStyle selectByCode(String styleCode) {
        StoreStyleDTO storeStyleDTO = storeStyleDomain.getByStyleCode(styleCode);
        return TransferUtils.transfer(storeStyleDTO, StoreStyle.class);
    }
}
