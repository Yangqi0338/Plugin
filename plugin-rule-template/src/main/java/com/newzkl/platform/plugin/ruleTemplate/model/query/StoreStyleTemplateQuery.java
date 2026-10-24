package com.newzkl.platform.plugin.ruleTemplate.model.query;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.enums.StoreStyleTemplateEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 门店样式模板查询条件
 *
 * <p>type 区分普通、样板店与引用模板；非样板店类型仅查询当前账号创建的数据</p>
 *
 * @author niu
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class StoreStyleTemplateQuery extends BizPageQuery {
    /**
     * 模板业务编码
     */
    private String code;

    /**
     * 审核状态
     */
    private AuditEnum.State auditState;

    /**
     * 排除的模板状态
     */
    private StoreStyleTemplateEnum.State stateNot;

    /**
     * 模板状态集合
     */
    private List<StoreStyleTemplateEnum.State> stateList;

    public void setState(StoreStyleTemplateEnum.State state) {
        this.stateList = doWrapperList(stateList, state);
    }

    /**
     * 样式code
     */
    private String styleCode;

    /**
     * 样板店名称
     */
    private String name;

    /**
     * 创建人id
     */
    private Long creatorId;

    /**
     * 创建人名
     */
    private String createName;

    /**
     * 类型
     */
    private List<StoreStyleTemplateEnum.Type> typeList;
    public void setType(StoreStyleTemplateEnum.Type type){
        this.typeList = doWrapperList(this.typeList, type);
    }

    /**
     * 是否查询样板店模板
     */
    private CommonEnum.YesOrNo isModelShop;

    /**
     * 源模板ID
     */
    private String modelShopCode;

    /**
     * 放行
     */
    @JsonIgnore
    private CommonEnum.YesOrNo filter;
}

