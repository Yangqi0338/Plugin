package com.newzkl.platform.plugin.fission.model.dto;

import com.newzkl.platform.plugin.fission.model.enums.BrandCoopEnum;
import lombok.Data;

import java.util.List;

/**
 * 品牌共建申请产品资料
 *
 * <p>一次申请可添加多个产品, 每个产品一行存 brand_coop_apply_product 表</p>
 *
 * @author noah
 */
@Data
public class BrandCoopApplyProduct {

    /**
     * 产品资料主键
     */
    private Long id;
    /**
     * 所属申请单主键
     */
    private Long applyId;
    /**
     * 产品名称
     */
    private String productName;
    /**
     * 产品图片 (1-5 张)
     */
    private List<String> images;
    /**
     * 年产能
     */
    private String capacity;
    /**
     * 生产方式
     */
    private BrandCoopEnum.ProduceType produceType;
    /**
     * 资质证书
     */
    private List<String> certificates;
    /**
     * 质检报告
     */
    private String qualityReport;
    /**
     * 产品卖点
     */
    private String sellingPoint;
}
