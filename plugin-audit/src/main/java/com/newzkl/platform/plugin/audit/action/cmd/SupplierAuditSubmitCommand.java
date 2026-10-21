package com.newzkl.platform.plugin.audit.action.cmd;

import com.newzkl.platform.base.biz.account.model.vo.CompanyInfoVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/**
 * 供应商审核提交命令
 *
 * <p>供应商注册后补充企业资质资料提交审核的入参, companyInfo 为结构化对象, 透出前端字段契约。
 * 企业资质为审核必填项, 缺失时在入口直接拦下: 否则会落一条 companyInfo 为空的「审核中」记录,
 * 该记录既不能通过审核, 也无法重新提交, 只能先拒绝一次才能回到可提交态。</p>
 *
 * @param companyInfo 企业资质信息
 * @author KC
 */
public record SupplierAuditSubmitCommand(@NotNull(message = "企业资质信息不能为空") @Valid CompanyInfoVO companyInfo) {
}
