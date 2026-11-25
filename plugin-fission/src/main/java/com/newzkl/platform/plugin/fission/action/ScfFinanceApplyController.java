package com.newzkl.platform.plugin.fission.action;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.fission.action.cmd.ScfApplyAuditRefuseCommand;
import com.newzkl.platform.plugin.fission.action.cmd.ScfApplySubmitCommand;
import com.newzkl.platform.plugin.fission.domain.ScfFinanceApplyDomain;
import com.newzkl.platform.plugin.fission.model.dto.ScfFinanceApply;
import com.newzkl.platform.plugin.fission.model.query.ScfFinanceApplyQuery;
import com.newzkl.platform.plugin.fission.model.res.ScfFinanceApplyStatusRes;
import com.newzkl.platform.plugin.fission.model.res.ScfFinanceQuotaRes;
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
 * 供应链金融申请控制器
 *
 * <p>供应链金融内联模式: 供应商预申请表单录入发起垫资代采/应收账款融资申请,
 * 平台人工审核, 审核态直接落主数据。列表查询平台端与供应商端共用单端点,
 * 数据范围按登录端收敛: 供应商强制只查自己, 平台端全量</p>
 *
 * @author noah
 */
@RoleLimit(client = AccountEnum.Client.ADMIN)
@RestController("scfApplyController")
@RequestMapping("/scf/financeApply")
@RequiredArgsConstructor
public class ScfFinanceApplyController {

    private final ScfFinanceApplyDomain scfFinanceApplyDomain;

    /**
     * 供应商提交供应链金融申请
     *
     * <p>同一产品类型存在待审核申请时拒绝提交, 不同类型互不影响;
     * 被拒后可重新填写提交 (落新行保留历史)。申请编号与审核态由服务端生成, accountId 取登录态</p>
     *
     * @param command 供应链金融申请提交命令
     * @return 申请单主键
     */
    @RoleLimit(client = AccountEnum.Client.SUPPLIER)
    @PostMapping("/submit")
    public PlatformResult<Long> submit(@Validated @RequestBody ScfApplySubmitCommand command) {
        ScfFinanceApply apply = TransferUtils.transfer(command, ScfFinanceApply::new);
        apply.setAccountId(SecurityUtils.getAccountId());
        return PlatformResult.success(scfFinanceApplyDomain.submitScfFinanceApply(apply));
    }

    /**
     * 供应链金融申请列表 (平台端与供应商端共用)
     *
     * <p>数据范围按登录端收敛: 供应商强制 accountId=登录态只查自己, 平台端全量。
     * 审核态兜底只在调用方未指定时生效: 默认看待审核/通过/未通过三态,
     * 排序默认创建时间倒序 (DAO 内)</p>
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @RoleLimit(client = {AccountEnum.Client.SUPPLIER, AccountEnum.Client.ADMIN})
    @PostMapping("/page")
    public PlatformResult<Page<ScfFinanceApply>> page(@RequestBody ScfFinanceApplyQuery query) {
        if (AccountEnum.Client.SUPPLIER == SecurityUtils.getClient()) {
            query.setAccountId(SecurityUtils.getAccountId());
        }
        if (query.getAuditState() == null && CollUtil.isEmpty(query.getAuditStateList())) {
            query.setAuditStateList(List.of(AuditEnum.State.AUDITING, AuditEnum.State.SUCCESS, AuditEnum.State.FAIL));
        }
        return PlatformResult.success(scfFinanceApplyDomain.scfFinanceApplyPage(query));
    }

    /**
     * 供应链金融申请详情
     *
     * <p>平台端审核页用</p>
     *
     * @param applyId 申请单主键
     * @return 申请单详情
     */
    @GetMapping("/detail")
    public PlatformResult<ScfFinanceApply> detail(@RequestParam("applyId") Long applyId) {
        return PlatformResult.success(scfFinanceApplyDomain.scfFinanceApplyDetail(applyId));
    }

    /**
     * 供应链金融申请审核通过
     *
     * @param applyId 申请单主键
     * @return 操作结果
     */
    @FuncPermission("供应链金融申请审核")
    @PostMapping("/pass")
    public PlatformResult<String> pass(@RequestParam("applyId") Long applyId) {
        scfFinanceApplyDomain.pass(applyId);
        return PlatformResult.success();
    }

    /**
     * 供应链金融申请审核拒绝
     *
     * @param command 审核拒绝命令 (含拒绝原因)
     * @return 操作结果
     */
    @FuncPermission("供应链金融申请审核")
    @PostMapping("/refuse")
    public PlatformResult<String> refuse(@Validated @RequestBody ScfApplyAuditRefuseCommand command) {
        scfFinanceApplyDomain.refuse(command.applyId(), command.reason());
        return PlatformResult.success();
    }

    /**
     * 供应商授信额度查询
     *
     * <p>垫资代采/应收账款融资各类型额度首次查询随机初始化 (30-100 万整数) 并固化,
     * 综合授信额度为两类型之和; accountId 取登录态</p>
     *
     * @return 授信额度出参 (含综合额度)
     */
    @RoleLimit(client = AccountEnum.Client.SUPPLIER)
    @GetMapping("/quota")
    public PlatformResult<ScfFinanceQuotaRes> quota() {
        return PlatformResult.success(scfFinanceApplyDomain.scfFinanceQuota(SecurityUtils.getAccountId()));
    }

    /**
     * 供应商申请情况查询 (快态页)
     *
     * <p>垫资代采/应收账款融资各产品类型固定返回一条, 取该类型最新一次申请的审核态;
     * 从未申请的类型审核态为空, accountId 取登录态</p>
     *
     * @return 申请情况出参
     */
    @RoleLimit(client = AccountEnum.Client.SUPPLIER)
    @GetMapping("/applyStatus")
    public PlatformResult<ScfFinanceApplyStatusRes> applyStatus() {
        return PlatformResult.success(scfFinanceApplyDomain.scfFinanceApplyStatus(SecurityUtils.getAccountId()));
    }
}
