package com.newzkl.platform.plugin.appmarket.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketPerformanceDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketPerformanceDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketPerformanceSummaryDTO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketPerformanceAccountQuery;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketPerformanceSummaryQuery;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 应用市场业绩查询控制器 (管理端)
 *
 * @author noah
 */
@RestController
@RequestMapping("/appmarket/performance")
@RequiredArgsConstructor
@FuncPermission(value = "应用市场业绩查询", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
public class AppMarketPerformanceController {

    private final AppMarketPerformanceDomain appMarketPerformanceDomain;

    /**
     * 账户业绩明细分页
     *
     * @param query 查询条件
     * @return 业绩明细分页, 按支付时间倒序
     */
    @PostMapping("/accountPage")
    @FuncPermission(value = "账户业绩明细分页", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Page<AppMarketPerformanceDTO>> accountPage(
            @RequestBody AppMarketPerformanceAccountQuery query) {
        return PlatformResult.success(appMarketPerformanceDomain.pageAccount(query));
    }

    /**
     * 全员业绩汇总分页
     *
     * @param query 查询条件
     * @return 归属人业绩汇总分页
     */
    @PostMapping("/summaryPage")
    @FuncPermission(value = "全员业绩汇总分页", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Page<AppMarketPerformanceSummaryDTO>> summaryPage(
            @Valid @RequestBody AppMarketPerformanceSummaryQuery query) {
        return PlatformResult.success(appMarketPerformanceDomain.summaryPage(query));
    }
}
