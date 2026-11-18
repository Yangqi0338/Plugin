package com.newzkl.platform.plugin.fission.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.plugin.fission.model.enums.BrandCoopEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.util.List;

/**
 * 品牌共建申请产品资料
 *
 * <p>一次申请可添加多个产品, 每个产品一行, 经 applyId 关联 brand_coop_apply 主表</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class BrandCoopApplyProductDO extends BaseDO {

    /**
     * 所属申请单主键 (查询)
     */
    @Index
    private Long applyId;
    /**
     * 产品名称
     */
    private String productName;
    /**
     * 产品图片 (1-5 张, JSON 列)
     */
    @JsonSerializable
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
     * 资质证书 (JSON 列)
     */
    @JsonSerializable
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
