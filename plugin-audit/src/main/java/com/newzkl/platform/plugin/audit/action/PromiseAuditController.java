package com.newzkl.platform.plugin.audit.action;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.audit.action.cmd.PromiseAuditRefuseCommand;
import com.newzkl.platform.plugin.audit.action.cmd.PromiseFlowSubmitCommand;
import com.newzkl.platform.plugin.audit.application.PromiseAuditService;
import com.newzkl.platform.plugin.audit.model.dto.PromiseFlow;
import com.newzkl.platform.plugin.audit.model.query.PromiseFlowQuery;
import com.newzkl.platform.plugin.audit.model.res.PromisePendingRes;
import com.newzkl.platform.plugin.audit.domain.PromiseFlowDomain;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 保证金审核控制器
 *
 * <p>保证金审核第二线内联模式: 供应商线下打款后填金额、传凭证提交, 平台人工审核。
 * 审核态直接落 promise_flow 主数据, 无审批流引擎、无快照、无 MQ 回调。保证金流水与审核归属 audit 域,
 * 自持实体与 CRUD。本类只做参数接收与薄委托: 写端点跨域编排 (finance 充值、account 供应商
 * 主数据回写、事务边界) 在 {@link PromiseAuditService}。</p>
 *
 * @author KC
 */
@RoleLimit(client = AccountEnum.Client.ADMIN)
@RestController("auditPluginPromiseAuditController")
@RequestMapping("/audit/promise")
@RequiredArgsConstructor
public class PromiseAuditController {

    private final PromiseAuditService promiseAuditService;
    private final PromiseFlowDomain promiseFlowDomain;

    /**
     * 供应商提交保证金流水单
     *
     * @param command 保证金流水提交命令
     * @return 保证金流水单主键
     */
    @RoleLimit(client = AccountEnum.Client.SUPPLIER)
    @PostMapping("/submit")
    public PlatformResult<Long> submit(@Validated @RequestBody PromiseFlowSubmitCommand command) {
        return PlatformResult.success(promiseAuditService.submit(command));
    }

    /**
     * 供应商端查询保证金待缴信息
     *
     * <p>9308: 返回应付保证金 + 当前待缴单(CUSTOM) + 最新流水(被拒时含拒绝原因),
     * accountId 取登录态, 供应商只能看自己</p>
     *
     * @return 待缴信息
     */
    @RoleLimit(client = AccountEnum.Client.SUPPLIER)
    @PostMapping("/pending")
    public PlatformResult<PromisePendingRes> pending() {
        return PlatformResult.success(promiseAuditService.pending(SecurityUtils.getAccountId()));
    }

    /**
     * 保证金审核列表
     *
     * <p>审核列表排除未提交态: 前端未指定审核态且非待缴页签时兜底为待审核/通过/未通过三态,
     * 指定则按前端条件筛。9308: {@code pendingOnly=true} 为「待缴」页签, 查 CUSTOM(待缴未提交)
     * + FAIL(被拒待重提), 此时不做三态兜底</p>
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @PostMapping("/page")
    public PlatformResult<Page<PromiseFlow>> page(@RequestBody PromiseFlowQuery query) {
        if (!Boolean.TRUE.equals(query.getPendingOnly())
                && query.getAuditState() == null && CollUtil.isEmpty(query.getAuditStateList())) {
            query.setAuditStateList(List.of(AuditEnum.State.AUDITING, AuditEnum.State.SUCCESS, AuditEnum.State.FAIL));
        }
        return PlatformResult.success(promiseFlowDomain.promiseFlowPage(query));
    }

    /**
     * 保证金审核详情
     *
     * @param promiseFlowId 保证金流水单主键
     * @return 保证金流水详情
     */
    @GetMapping("/detail")
    public PlatformResult<PromiseFlow> detail(@RequestParam("promiseFlowId") Long promiseFlowId) {
        return PlatformResult.success(promiseFlowDomain.promiseFlow(promiseFlowId));
    }

    /**
     * 保证金审核通过
     *
     * @param promiseFlowId 保证金流水单主键
     * @return 操作结果
     */
    @PostMapping("/pass")
    public PlatformResult<String> pass(@RequestParam("promiseFlowId") Long promiseFlowId) {
        promiseAuditService.pass(promiseFlowId);
        return PlatformResult.success();
    }

    /**
     * 保证金审核拒绝
     *
     * @param command 保证金审核拒绝命令
     * @return 操作结果
     */
    @PostMapping("/refuse")
    public PlatformResult<String> refuse(@Validated @RequestBody PromiseAuditRefuseCommand command) {
        promiseAuditService.refuse(command.promiseFlowId(), command.reason());
        return PlatformResult.success();
    }
}
