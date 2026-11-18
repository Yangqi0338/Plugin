package com.newzkl.platform.plugin.fission.action;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.fission.action.cmd.BrandCoopApplySubmitCommand;
import com.newzkl.platform.plugin.fission.action.cmd.BrandCoopAuditRefuseCommand;
import com.newzkl.platform.plugin.fission.domain.BrandCoopApplyDomain;
import com.newzkl.platform.plugin.fission.model.dto.BrandCoopApply;
import com.newzkl.platform.plugin.fission.model.dto.BrandCoopApplyProduct;
import com.newzkl.platform.plugin.fission.model.query.BrandCoopApplyQuery;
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
 * 品牌共建申请控制器
 *
 * <p>泽舟共建内联模式: 供应商表单录入发起共建请求, 平台人工审核, 审核态直接落主数据。
 * 列表查询平台端与供应商端共用单端点, 数据范围按登录端收敛:
 * 供应商强制只查自己, 平台端全量</p>
 *
 * @author noah
 */
@RoleLimit(client = AccountEnum.Client.ADMIN)
@RestController("brandCoopApplyController")
@RequestMapping("/brandCoop/apply")
@RequiredArgsConstructor
public class BrandCoopApplyController {

    private final BrandCoopApplyDomain brandCoopApplyDomain;

    /**
     * 供应商提交品牌共建申请
     *
     * <p>存在待审核申请时拒绝提交; 被拒后可重新填写提交 (落新行保留历史)。
     * 申请编号与审核态由服务端生成, accountId 取登录态</p>
     *
     * @param command 共建申请提交命令
     * @return 申请单主键
     */
    @RoleLimit(client = AccountEnum.Client.SUPPLIER)
    @PostMapping("/submit")
    public PlatformResult<Long> submit(@Validated @RequestBody BrandCoopApplySubmitCommand command) {
        BrandCoopApply apply = TransferUtils.transfer(command, BrandCoopApply::new);
        apply.setAccountId(SecurityUtils.getAccountId());
        apply.setProductList(TransferUtils.transfers(command.products(), BrandCoopApplyProduct.class));
        return PlatformResult.success(brandCoopApplyDomain.submitBrandCoopApply(apply));
    }

    /**
     * 品牌共建申请列表 (平台端与供应商端共用)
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
    public PlatformResult<Page<BrandCoopApply>> page(@RequestBody BrandCoopApplyQuery query) {
        if (AccountEnum.Client.SUPPLIER == SecurityUtils.getClient()) {
            query.setAccountId(SecurityUtils.getAccountId());
        }
        if (query.getAuditState() == null && CollUtil.isEmpty(query.getAuditStateList())) {
            query.setAuditStateList(List.of(AuditEnum.State.AUDITING, AuditEnum.State.SUCCESS, AuditEnum.State.FAIL));
        }
        return PlatformResult.success(brandCoopApplyDomain.brandCoopApplyPage(query));
    }

    /**
     * 品牌共建申请详情
     *
     * <p>平台端审核页用, 含产品资料列表</p>
     *
     * @param applyId 申请单主键
     * @return 申请单详情 (含产品列表)
     */
    @GetMapping("/detail")
    public PlatformResult<BrandCoopApply> detail(@RequestParam("applyId") Long applyId) {
        return PlatformResult.success(brandCoopApplyDomain.brandCoopApplyDetail(applyId));
    }

    /**
     * 品牌共建申请审核通过
     *
     * @param applyId 申请单主键
     * @return 操作结果
     */
    @PostMapping("/pass")
    public PlatformResult<String> pass(@RequestParam("applyId") Long applyId) {
        brandCoopApplyDomain.pass(applyId);
        return PlatformResult.success();
    }

    /**
     * 品牌共建申请审核拒绝
     *
     * @param command 审核拒绝命令 (含拒绝原因)
     * @return 操作结果
     */
    @PostMapping("/refuse")
    public PlatformResult<String> refuse(@Validated @RequestBody BrandCoopAuditRefuseCommand command) {
        brandCoopApplyDomain.refuse(command.applyId(), command.reason());
        return PlatformResult.success();
    }
}
