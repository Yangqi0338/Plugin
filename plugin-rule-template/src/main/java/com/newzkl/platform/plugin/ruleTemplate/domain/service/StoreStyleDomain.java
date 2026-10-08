package com.newzkl.platform.plugin.ruleTemplate.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleAppRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleRes;

import java.util.List;

/**
 * 门店样式
 */
public interface StoreStyleDomain {

    Page<StoreStyleRes> storeStylePage(StoreStyleQuery query);

    StoreStyleDTO create(StoreStyleReq req);

    void updateByCode(StoreStyleReq req);

    /**
     * 删除复制的样板店模板
     */
    void delete(String styleCode);

    /**
     * 复制模版样式
     */
    StoreStyleDTO copyStyle(String styleCode);

    StoreStyleDTO getDefaultStyle(String styleCode);

    StoreStyleDTO getByStyleCode(String styleCode);

    List<StoreStyleAppRes> queryStoreStyleAppList(StoreStyleQuery query);
}
