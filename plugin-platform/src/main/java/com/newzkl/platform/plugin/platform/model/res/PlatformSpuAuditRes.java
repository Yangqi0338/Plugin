package com.newzkl.platform.plugin.platform.model.res;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 平台 SPU 审核出参
 *
 * @author KC
 */
@Data
public class PlatformSpuAuditRes {

    /**
     * SPU ID
     */
    private Long id;

    /**
     * 供应商账号 ID
     */
    private Long accountId;

    /**
     * 所属租户 ID
     */
    private Long tenantId;

    /**
     * 商品名称
     */
    private String name;

    /**
     * 商品主图
     */
    private String img;

    /**
     * 分类 ID
     */
    private Long categoryId;

    /**
     * 商品状态
     */
    private SpuEnum.State state;

    /**
     * 供应商侧审核状态
     */
    private AuditEnum.State auditState;

    /**
     * 平台审核通过标记（兼容既有查询）
     */
    private CommonEnum.YesOrNo platformAuditFlag;

    /**
     * 供货价
     */
    private Money supplyPrice;

    /**
     * 渠道价
     */
    private Money salePrice;

    /**
     * 平台销售价
     */
    private Money platformSalePrice;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /** 平台复审状态，独立于租户初审。 */
    private AuditEnum.State platformAuditState;

    /** 平台复审拒绝原因，不覆盖初审拒绝原因。 */
    private String platformAuditReason;
}
