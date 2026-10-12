package com.newzkl.platform.plugin.ruleTemplate.model.query;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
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
     * 审核状态
     */
    private AuditEnum.State auditState;

    /**
     * 状态
     * @ext 取值范围: -1=默认, 0=禁用, 1=启用, 2=待审核
     */
    private StoreStyleTemplateEnum.State state;

    /**
     * 排除的模板状态
     */
    private StoreStyleTemplateEnum.State stateNot;

    /**
     * 模板状态集合
     */
    private List<StoreStyleTemplateEnum.State> stateList;

    /**
     * 样式code
     */
    private String styleCode;

    /**
     * 样板店名称
     */
    private String modelShopName;

    /**
     * 创建人id
     */
    private Long creatorId;

    /**
     * 创建人名
     */
    private String createName;

    /**
     * 是否样板店
     */
    private StoreStyleTemplateEnum.Type type;
    /**
     * 源模板ID
     */
    private Long modelShopId;
}
