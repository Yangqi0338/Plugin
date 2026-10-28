package com.newzkl.platform.plugin.bi.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.application.service.BlockchainStatService;
import com.newzkl.platform.plugin.bi.model.res.admin.BlockchainOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.EvidenceDataStatRes;
import com.newzkl.platform.plugin.bi.model.res.admin.VerifyQueryStatRes;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 平台端存证链统计控制器
 */
@RestController("biAdminBlockchainController")
@RequestMapping("/bi/admin/blockchain")
@RequiredArgsConstructor
@RoleLimit(client = {AccountEnum.Client.ADMIN})
public class BIAdminBlockchainController {

    private final BlockchainStatService blockchainStatService;

    /**
     * 存证链总览统计
     *
     * @return 累计存证/今日/昨日/已签发证书/累计核验查询
     */
    @PostMapping("/overview")
    public PlatformResult<BlockchainOverviewRes> overview() {
        return PlatformResult.success(blockchainStatService.overview());
    }

    /**
     * 存证链存证数据统计
     *
     * @return 类型分布(累计) + 近 30 天趋势
     */
    @PostMapping("/evidence/statistics")
    public PlatformResult<EvidenceDataStatRes> evidenceStatistics() {
        return PlatformResult.success(blockchainStatService.evidenceStatistics());
    }

    /**
     * 存证链核验查询统计
     *
     * @return 今日/昨日核验、通过率、异常拦截、渠道分布
     */
    @PostMapping("/verify/statistics")
    public PlatformResult<VerifyQueryStatRes> verifyStatistics() {
        return PlatformResult.success(blockchainStatService.verifyStatistics());
    }
}
