package com.newzkl.platform.plugin.ruleTemplate.domain.repository;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleQuery;

/**
 * 门店样式仓储接口
 *
 * <p>model 契约类直用 biz-store-model(D2), 不再重复造 DTO</p>
 */
public interface StoreStyleRepository {

    Page<StoreStyleDTO> storeStylePage(StoreStyleQuery query);

    StoreStyleDTO create(StoreStyleDTO storeStyle);

    void update(StoreStyleDTO storeStyle);

    StoreStyleDTO detail(StoreStyleQuery query);

    default StoreStyleDTO detail(String styleCode) {
        if (StrUtil.isBlank(styleCode)) return null;
        StoreStyleQuery query = new StoreStyleQuery();
        query.setStyleCode(styleCode);
        return detail(query);
    }

    /**
     * 删除样式
     */
    int delete(StoreStyleQuery query);
}
