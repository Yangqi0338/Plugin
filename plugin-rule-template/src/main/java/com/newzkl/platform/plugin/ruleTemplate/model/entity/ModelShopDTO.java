package com.newzkl.platform.plugin.ruleTemplate.model.entity;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import lombok.Data;
import org.dromara.autotable.annotation.Index;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

/**
 * @author 样板店
 */
@Data
public class ModelShopDTO extends BaseDTO {
    /**
     * 样板店名称
     */
    private String modelShopName;

    /**
     * 样板店描述
     */
    private String modelDescription;

    /**
     * 审核状态
     */
    private AuditEnum.State auditState;

    /**
     * 审核信息
     */
    private String auditInfo;

    /**
     * 样式code
     */
    private String styleCode;

    /**
     * 状态
     */
    private CommonEnum.YesOrNo state;

    /**
     * 门店数
     */
    private Integer storeNum;

    /**
     * 使用门店数
     */
    private Integer useStoreNum;

    /**
     * 源样式code
     */
    private String sourceStyleCode;

    /**
     * 源门店样式
     */
    @JsonSerializable
    private ModelStyleContentInfo modelStyleContentInfo;
}