package com.newzkl.platform.plugin.ruleTemplate.domain.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleRes;

import java.util.List;

/**
 * 门店样式仓储接口
 */
public interface StoreStyleRepository {
    Page<StoreStyleDTO> storeStylePage(StoreStyleQuery query);

    void create(StoreStyleDTO storeStyle);

    void update(StoreStyleDTO storeStyle);

    List<StoreStyleDTO> getByStoreStyleList(List<String> storeStyleList);

    StoreStyleDTO getByStyleCode(String storeStyle);

    /**
     * 获取自己的模板
     */
    StoreStyleDTO getOneselfStyle(String storeStyle);

    /**
     * 删除复制的样板店模板
     */
    void deleteCopyStyle(String styleCode);

}