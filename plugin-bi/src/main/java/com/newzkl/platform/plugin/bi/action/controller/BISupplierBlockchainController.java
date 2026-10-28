package com.newzkl.platform.plugin.bi.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.application.service.SupplierBlockchainStatService;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierEvidenceDataStatRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierEvidenceOverviewRes;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 供应商端存证链统计控制器
 */
@RestController("biSupplierBlockchainController")
@RequestMapping("/bi/supplier/blockchain")
@RequiredArgsConstructor
@RoleLimit(client = {AccountEnum.Client.SUPPLIER})
public class BISupplierBlockchainController {

    private final SupplierBlockchainStatService supplierBlockchainStatService;

    /**
     * 供应商存证链总览统计
     *
     * @return 累计存证/今日/昨日/已签发证书/累计核验查询
     */
    @PostMapping("/overview")
    public PlatformResult<SupplierEvidenceOverviewRes> overview() {
        return PlatformResult.success(supplierBlockchainStatService.overview());
    }

    /**
     * 供应商存证数据统计
     *
     * @return 类型分布(累计) + 近 30 天趋势
     */
    @PostMapping("/evidence/statistics")
    public PlatformResult<SupplierEvidenceDataStatRes> evidenceStatistics() {
        return PlatformResult.success(supplierBlockchainStatService.evidenceStatistics());
    }
}
