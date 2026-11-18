package com.newzkl.platform.plugin.fission.action.cmd;

import com.newzkl.platform.plugin.fission.model.enums.BrandCoopEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 品牌共建申请产品资料命令
 *
 * <p>提交申请表单第三步「产品资料」的嵌套入参, 一次申请可携带多个产品</p>
 *
 * @param productName   产品名称 (50 字内)
 * @param images        产品图片 (1-5 张)
 * @param capacity      年产能
 * @param produceType   生产方式
 * @param certificates  资质证书 (至多 5 张)
 * @param qualityReport 质检报告
 * @param sellingPoint  产品卖点 (200 字内)
 * @author noah
 */
public record BrandCoopApplyProductCommand(
        @NotBlank @Size(max = 50) String productName,
        @NotNull @Size(min = 1, max = 5) List<String> images,
        String capacity,
        @NotNull BrandCoopEnum.ProduceType produceType,
        @Size(max = 5) List<String> certificates,
        String qualityReport,
        @Size(max = 200) String sellingPoint) {
}
