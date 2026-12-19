package com.newzkl.platform.plugin.mmt.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.mmt.application.service.MmtFinanceService;
import com.newzkl.platform.plugin.mmt.model.req.MmtAlterRecordQuery;
import com.newzkl.platform.plugin.mmt.model.req.MmtPaymentRecordQuery;
import com.newzkl.platform.plugin.mmt.model.req.MmtPurseSummaryReq;
import com.newzkl.platform.plugin.mmt.model.req.MmtPurseUserQuery;
import com.newzkl.platform.plugin.mmt.model.res.MmtAlterRecordRes;
import com.newzkl.platform.plugin.mmt.model.res.MmtPaymentRecordRes;
import com.newzkl.platform.plugin.mmt.model.res.MmtPurseSummaryRes;
import com.newzkl.platform.plugin.mmt.model.res.MmtPurseUserRes;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * MMT 财务账户查询控制器
 */
@RestController("mmtFinanceController")
@RequestMapping("/mmt/admin/finance")
@RequiredArgsConstructor
@RoleLimit(client = {AccountEnum.Client.MMT_CHANNEL})
public class MmtFinanceController {

    private final MmtFinanceService mmtFinanceService;

    /**
     * 查询全量账户钱包科目汇总
     *
     * @param req 汇总查询
     * @return 汇总结果
     */
    @PostMapping("/purse/summary")
    public PlatformResult<MmtPurseSummaryRes> purseSummary(@RequestBody @Valid MmtPurseSummaryReq req) {
        return PlatformResult.success(mmtFinanceService.purseSummary(req));
    }

    /**
     * 分页查询余额与 CCI币账户用户列表
     *
     * @param query 查询条件
     * @return 用户列表分页
     */
    @PostMapping("/purse/users")
    public PlatformResult<Page<MmtPurseUserRes>> purseUsers(@RequestBody @Valid MmtPurseUserQuery query) {
        return PlatformResult.success(mmtFinanceService.purseUsers(query));
    }

    /**
     * 分页查询全量支付记录
     *
     * @param query 查询条件
     * @return 支付记录分页
     */
    @PostMapping("/payment/records")
    public PlatformResult<Page<MmtPaymentRecordRes>> paymentRecords(
            @RequestBody @Valid MmtPaymentRecordQuery query) {
        return PlatformResult.success(mmtFinanceService.paymentRecords(query));
    }

    /**
     * 分页查询全量动账记录
     *
     * @param query 查询条件
     * @return 动账记录分页
     */
    @PostMapping("/purse/alter-records")
    public PlatformResult<Page<MmtAlterRecordRes>> alterRecords(
            @RequestBody @Valid MmtAlterRecordQuery query) {
        return PlatformResult.success(mmtFinanceService.alterRecords(query));
    }
}
