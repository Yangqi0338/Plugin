package com.newzkl.platform.plugin.bi.application.service;

import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.plugin.bi.domain.service.impl.SupplierMarketOverviewDomain;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierMarketOverviewRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * 供应商市场商品总览用例
 */
@Service
@RequiredArgsConstructor
public class SupplierMarketOverviewService {

    private final SupplierMarketOverviewDomain domain;

    /**
     * 查询登录供应商绑定市场的商品总览
     *
     * @return 市场名称和商品选品指标
     */
    public SupplierMarketOverviewRes overview() {
        Long supplierId = SecurityUtils.getAccountId();
        return domain.overview(supplierId, LocalDate.now());
    }
}
