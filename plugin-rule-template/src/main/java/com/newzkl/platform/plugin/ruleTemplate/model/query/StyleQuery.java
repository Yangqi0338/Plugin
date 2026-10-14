package com.newzkl.platform.plugin.ruleTemplate.model.query;

import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;

import java.util.List;

/**
 * 门店样式查询对象
 */
@Data
public class StyleQuery extends BizPageQuery {

    /**
     * 查询内容
     * @ext 匹配样式名称/ID
     */
    private String searchContent;

    /**
     * 状态
     */
    private StoreStyleEnum.State state;
    /**
     * 需排除的样式状态
     */
    private StoreStyleEnum.State stateNot;

    /**
     * 样式code
     */
    private List<String> codeList;
    public void setCode(String code) {
        this.codeList = doWrapperList(codeList, code);
    }

    /**
     * 所属模板 编码
     */
    private String templateCode;
    /**
     * 页面类型
     */
    private StoreStyleEnum.PageType pageType;
}

