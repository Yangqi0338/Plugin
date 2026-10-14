package com.newzkl.platform.plugin.ruleTemplate.application.service.impl;

import com.newzkl.platform.base.biz.store.domain.adapt.spi.StoreStyleSpi;
import com.newzkl.platform.base.biz.store.model.store.entity.StoreStyleInfo;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StyleDomain;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 门店样式查询扩展实现
 */
@Service
@RequiredArgsConstructor
public class StoreStyleSpiImpl implements StoreStyleSpi {

    /**
     * 样式业务查询
     */
    private final StyleDomain styleDomain;

    /**
     * 按样式编码提供门店查询所需的样式信息
     *
     * <p>此为内部 SPI 读取，不施加编辑者归属条件，以支持读取其它账号的门店样式</p>
     *
     * @param styleCode 门店绑定的样式编码
     * @return 门店样式信息；样式不存在或非 ACTIVE 时返回 null
     */
    @Override
    public StoreStyleInfo selectByCode(String styleCode) {
        return TransferUtils.transfer(styleDomain.getActiveStyle(styleCode), StoreStyleInfo.class);
    }
}

