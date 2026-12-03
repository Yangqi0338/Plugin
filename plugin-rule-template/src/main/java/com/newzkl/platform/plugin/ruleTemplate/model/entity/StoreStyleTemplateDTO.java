package com.newzkl.platform.plugin.ruleTemplate.model.entity;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.enums.StoreStyleTemplateEnum;
import lombok.Data;
import java.util.List;

/**
 * 门店样式模板，维护默认首页及样式集合
 */
@Data
public class StoreStyleTemplateDTO extends BaseDTO {
    /**
     * 模板业务编码
     */
    private String code;
    /**
     * 模板名称
     */
    private String name;

    /**
     * 模板描述
     */
    private String description;

    /**
     * 审核状态
     */
    private AuditEnum.State auditState;

    /**
     * 审核信息
     */
    private String auditInfo;

    /**
     * 默认首页样式编码
     */
    private String styleCode;

    /**
     * 状态
     */
    private StoreStyleTemplateEnum.State state;

    /**
     * 门店数
     */
    private Integer storeNum;

    /**
     * 使用门店数
     */
    private Integer useStoreNum;
    /**
     * 模板类型
     */
    private StoreStyleTemplateEnum.Type type;
    /**
     * 模板内全部样式编码，包含默认首页编码
     */
    private List<String> styleCodeList;
    /**
     * 样板店创建人id
     */
    private Long modelShopCreatorId;
    /**
     * 样板店ID
     */
    private String modelShopCode;

    /**
     * 导航配置 (前端生成的 JSON 字符串, 原样存储)
     */
    private String navConfig;

    /**
     * 是否是样板店模板
     */
    private CommonEnum.YesOrNo isModelShop;

}

