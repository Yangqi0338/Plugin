package com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCode;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.plugin.ruleTemplate.model.enums.StoreStyleTemplateEnum;
import com.baomidou.mybatisplus.annotation.TableField;
import com.newzkl.platform.base.common.core.mybatis.handler.CharSequenceCommaListTypeHandler;
import lombok.Data;
import java.util.List;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;
import org.dromara.mpe.autofill.annotation.DefaultValue;

/**
 * 门店样式模板持久化对象
 */
@Data
@TableName(autoResultMap = true)
public class StoreStyleTemplateDO extends BaseDO {

    /**
     * 模板业务编码
     */
    @Index
    @BusinessCode(BusinessType.STORE_STYLE_TEMPLATE)
    private String code;

    /**
     * 模板名称
     */
    @Index
    private String name;

    /**
     * 模板描述
     */
    private String description;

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
     * 默认首页样式编码
     */
    @Index
    private String styleCode;

    /**
     * 状态
     */
    @DefaultValue("1")
    private StoreStyleTemplateEnum.State state;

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
    /**
     * 是否样板店
     */
    @DefaultValue("0")
    private StoreStyleTemplateEnum.Type type;
    /**
     * 模板内全部样式编码，包含默认首页编码
     */
    @ColumnType(value = MysqlTypeConstant.TEXT)
    @TableField(typeHandler = CharSequenceCommaListTypeHandler.class)
    private List<String> styleCodeList;
    /**
     * 源创建人ID
     */
    @TableField
    private Long modelShopCreatorId;
    /**
     * 源模板编码
     */
    @TableField
    private String modelShopCode;

    /**
     * 导航配置 (前端生成的 JSON 字符串, 原样存储)
     */
    @ColumnType(value = MysqlTypeConstant.TEXT)
    private String navConfig;

    /**
     * 是否是样板店模板
     */
    private CommonEnum.YesOrNo isModelShop;
}

