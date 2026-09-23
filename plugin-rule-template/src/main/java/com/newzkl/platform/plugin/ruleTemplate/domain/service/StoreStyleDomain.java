package com.newzkl.platform.plugin.ruleTemplate.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleCreateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleUpdateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleRes;

/**
 * 门店样式
 */
public interface StoreStyleDomain {

    Page<StoreStyleRes> storeStylePage(StoreStyleQuery query);

    void create(StoreStyleCreateReq req);

    void updateByCode(StoreStyleUpdateReq req);

    /**
     * 获取自己的模板
     */
    StoreStyleDTO getOneselfStyle(String storeStyle);

    /**
     * 删除复制的样板店模板
     */
    void deleteCopyStyle(String styleCode);

    /**
     * 复制模版样式
     */
    StoreStyleDTO copyStyle(String styleCode);

    StoreStyleDTO getDefaultStyle(String styleCode);

    StoreStyleDTO getByStyleCode(String styleCode);
}
