package com.newzkl.platform.plugin.audit.action;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.domain.service.SupplierClientDomain;
import com.newzkl.platform.base.biz.account.model.req.SupplierQuery;
import com.newzkl.platform.base.biz.account.model.res.SupplierAuditRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.EntitlementFree;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.audit.action.cmd.SupplierAuditRefuseCommand;
import com.newzkl.platform.plugin.audit.action.cmd.SupplierAuditSubmitCommand;
import com.newzkl.platform.plugin.audit.application.PromiseAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 供应商审核控制器
 *
 * <p>供应商审核内联模式: 审核状态直接落 supplier 主数据, 无审批流引擎、无快照、无 MQ 回调。
 * 提交/列表/详情/通过/拒绝五端点统一在 plugin-audit, 直接调用 biz-account 的
 * {@link SupplierClientDomain} 读写主数据; 审核通过的后置动作 (保证金待缴单) 属跨域编排,
 * 委托 {@link PromiseAuditService} 统一执行。</p>
 *
 * @author KC
 */
@RoleLimit(client = AccountEnum.Client.ADMIN)
@RestController("auditPluginSupplierAuditController")
@RequestMapping("/audit/supplier")
@RequiredArgsConstructor
public class SupplierAuditController {

    private final SupplierClientDomain supplierClientDomain;
    private final PromiseAuditService promiseAuditService;

    /**
     * 提交供应商审核
     *
     * @param command 供应商审核提交命令
     * @return 供应商账号主键
     */
    @RoleLimit(client = AccountEnum.Client.SUPPLIER)
    @EntitlementFree
    @PostMapping("/submit")
    public PlatformResult<Long> submit(@Validated @RequestBody SupplierAuditSubmitCommand command) {
        Long accountId = SecurityUtils.getAccountId();
        supplierClientDomain.supplierSubmitAudit(accountId, command.companyInfo());
        return PlatformResult.success(accountId);
    }

    /**
     * 供应商审核通过
     *
     * <p>跨域编排在 {@link PromiseAuditService#supplierAuditPass} 内统一完成:
     * 置 supplier 主数据为已入驻 + 审核通过 (企业名/行业/入驻时间), 并按应付保证金金额
     * 预建一条「保证金待缴」流水单供供应商后续提交时复用。</p>
     *
     * @param accountId 供应商账号主键
     * @return 操作结果
     */
    @PostMapping("/pass")
    public PlatformResult<String> pass(@RequestParam("accountId") Long accountId) {
        promiseAuditService.supplierAuditPass(accountId);
        return PlatformResult.success();
    }

    /**
     * 供应商审核拒绝
     *
     * <p>直接置 supplier 主数据审核状态为未通过并记录拒绝原因。</p>
     *
     * @param command 供应商审核拒绝命令
     * @return 操作结果
     */
    @PostMapping("/refuse")
    public PlatformResult<String> refuse(@Validated @RequestBody SupplierAuditRefuseCommand command) {
        supplierClientDomain.auditFail(command.accountId(), command.reason());
        return PlatformResult.success();
    }

    /**
     * 供应商审核列表
     *
     * <p>直接按 supplier 主数据的审核状态过滤分页。状态兜底只在调用方未指定时生效:
     * 审核台默认看「审核中 / 已入驻 / 未通过」三态; 未通过行在拒绝时已回 {@code state=INIT},
     * 故查询条件含 {@code auditState=FAIL} 时必须把 {@code INIT} 纳入, 否则「未通过」页签恒为空。</p>
     *
     * @param supplierQuery 供应商查询条件
     * @return 分页结果
     */
    @PostMapping("/page")
    public PlatformResult<Page<SupplierAuditRes>> page(@RequestBody SupplierQuery supplierQuery) {
        if (CollUtil.isEmpty(supplierQuery.getAuditStateList())) {
            supplierQuery.setAuditStateList(List.of(AuditEnum.State.AUDITING, AuditEnum.State.SUCCESS, AuditEnum.State.FAIL));
        }
        if (CollUtil.isEmpty(supplierQuery.getStateList())) {
            List<SupplierEnum.State> stateList = new ArrayList<>(List.of(SupplierEnum.State.AUDITING, SupplierEnum.State.NORMAL));
            // 未通过行的 state 已由拒绝流程回 INIT, 查 FAIL 时必须包含 INIT
            if (supplierQuery.getAuditStateList().contains(AuditEnum.State.FAIL)) {
                stateList.add(SupplierEnum.State.INIT);
            }
            supplierQuery.setStateList(stateList);
        }
        return PlatformResult.success(supplierClientDomain.supplierAuditPage(supplierQuery));
    }

    /**
     * 供应商审核详情
     *
     * <p>直接查 supplier 主数据单行返回。</p>
     *
     * @param supplierId 供应商账号主键
     * @return 供应商详情
     */
    @GetMapping("/detail")
    public PlatformResult<SupplierAuditRes> detail(@RequestParam("supplierId") Long supplierId) {
        return PlatformResult.success(supplierClientDomain.supplierAuditDetail(supplierId));
    }
}
