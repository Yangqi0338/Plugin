package com.newzkl.platform.plugin.ruleTemplate.model.query;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;

import java.util.List;

/**
 * 门店样式查询对象
 */
@Data
public class StoreStyleQuery extends PageQuery {

    /**
     * 查询内容
     * @ext 匹配样式名称/ID
     */
    private String searchContent;

    /**
     * 状态
     */
    private StoreStyleEnum.State state;
    private StoreStyleEnum.State stateNot;

    /**
     * 创建人ID
     */
    private Long creatorId;

    /**
     * 数据端
     */
    private AccountEnum.Client client;

    /**
     * 样式code
     */
    private List<String> styleCodeList;
    public void setStyleCode(String styleCode) {
        this.styleCodeList = doWrapperList(styleCodeList, styleCode);
    }

    /**
     * 是否是样板店
     */
    private CommonEnum.YesOrNo isModelShop;

    /**
     * 样板店id
     */
    private Long modelShopId;
}