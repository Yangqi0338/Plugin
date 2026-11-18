package com.newzkl.platform.plugin.fission.action.cmd;

import com.newzkl.platform.plugin.fission.model.enums.ScfFinanceTypeEnum;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * 供应链金融申请提交命令
 *
 * <p>供应商端预申请表单整体提交的入参 (垫资代采/应收账款融资共用, 经 financeType 区分)。
 * accountId 取登录态不入本命令, 申请编号与审核态由服务端生成</p>
 *
 * @param financeType       金融产品类型
 * @param merchantName      商家名称
 * @param applyAmount       预申请额度 (万元)
 * @param contactName       联系人
 * @param contactPhone      联系方式
 * @param creditNo          授信号
 * @param certificateNo     证书号
 * @param certificateImages 证书图片 (URL 列表)
 * @param applyRemark       申请说明 (500 字内)
 * @author noah
 */
public record ScfApplySubmitCommand(
        @NotNull ScfFinanceTypeEnum financeType,
        @NotBlank String merchantName,
        @NotNull @DecimalMin(value = "0.01") BigDecimal applyAmount,
        @NotBlank String contactName,
        @NotBlank String contactPhone,
        @NotBlank @Size(max = 64) String creditNo,
        @NotBlank String certificateNo,
        @NotEmpty List<String> certificateImages,
        @Size(max = 500) String applyRemark) {
}
