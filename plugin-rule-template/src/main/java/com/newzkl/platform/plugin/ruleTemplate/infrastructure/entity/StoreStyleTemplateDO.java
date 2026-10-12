package com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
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
     * 模板名称
     */
    @Index
    private String modelShopName;

    /**
     * 模板描述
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
    @TableField("source_creator_id")
    private Long modelShopCreatorId;
    /**
     * 源模板ID
     */
    private Long modelShopId;
}
