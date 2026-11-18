package com.newzkl.platform.plugin.fission.action.cmd;

import com.newzkl.platform.plugin.fission.model.enums.BrandCoopEnum;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 品牌共建申请提交命令
 *
 * <p>供应商端四步表单整体提交的入参 (基本信息/品牌共建主体/产品资料/共建意向)。
 * accountId 取登录态不入本命令, 申请编号与审核态由服务端生成</p>
 *
 * @param merchantName    商家名称
 * @param contact         联系人
 * @param contactPhone    联系方式
 * @param brandName       拟共建品牌 (20 字内)
 * @param brandCategory   品牌类目
 * @param buildPath       拟共建路径
 * @param productOverview 产品概述 (200 字内)
 * @param coopModes       拟共建模式 (多选)
 * @param expectChannels  期望通道 (多选)
 * @param supplement      补充说明 (200 字内)
 * @param products        产品资料列表
 * @author noah
 */
public record BrandCoopApplySubmitCommand(
        @NotBlank String merchantName,
        @NotBlank String contact,
        @NotBlank String contactPhone,
        @NotBlank @Size(max = 20) String brandName,
        @NotBlank String brandCategory,
        @NotNull BrandCoopEnum.BuildPath buildPath,
        @NotBlank @Size(max = 200) String productOverview,
        @NotEmpty List<BrandCoopEnum.CoopMode> coopModes,
        @NotEmpty List<BrandCoopEnum.ExpectChannel> expectChannels,
        @Size(max = 200) String supplement,
        @NotEmpty @Valid List<BrandCoopApplyProductCommand> products) {
}
