package com.newzkl.platform.plugin.bi.domain.adapt.api;

import com.newzkl.platform.base.biz.goods.facade.model.GoodsTagMaintainItem;
import com.newzkl.platform.base.biz.goods.facade.model.SpuTagCodeVO;

import java.util.List;

/**
 * 标签维护出站端口
 */
public interface GoodsTagStatApi {
    /**
     * 读取持久化标签
     *
     * @param tagCodes 标签编码
     * @return 持久化结果
     */
    List<SpuTagCodeVO> persisted(List<String> tagCodes);

    /**
     * 批量维护标签
     *
     * @param items 维护项
     */
    void maintain(List<GoodsTagMaintainItem> items);
}
