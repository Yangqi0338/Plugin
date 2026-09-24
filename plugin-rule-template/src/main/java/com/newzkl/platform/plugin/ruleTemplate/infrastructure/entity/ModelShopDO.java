package com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.ModelStyleContentInfo;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.ModelStyleInfo;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import lombok.Data;
import org.dromara.autotable.annotation.Index;
import org.dromara.mpe.autofill.annotation.DefaultValue;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

/**
 * 样板店
 */
@Data
@TableName(autoResultMap = true)
public class ModelShopDO extends BaseDO {

    /**
     * 渠道商id
     */
    @Index
    private Long channelId;

    /**
     * 样板店名称
     */
    @Index
    private String modelShopName;

    /**
     * 样板店描述
     */
    private String modelDescription;

    /**
     * 审核状态
     */
    @Index
    private AuditEnum.State auditState;

    /**
     * 审核信息
     */
    private String auditInfo;

    /**
     * 样式code
     */
    @Index
    private String styleCode;

    /**
     * 状态
     */
    private CommonEnum.YesOrNo state;

    /**
     * 源门店样式信息
     */
    @JsonSerializable
    private ModelStyleInfo modelStyleInfo;

    /**
     * 源门店样式内容信息
     */
    @JsonSerializable
    private ModelStyleContentInfo modelStyleContentInfo;

    /**
     * 门店数
     */
    @DefaultValue("0")
    private Integer storeNum;

    /**
     * 使用门店数
     */
    @DefaultValue("0")
    private Integer useStoreNum;
}