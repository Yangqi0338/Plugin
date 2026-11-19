package com.newzkl.platform.plugin.bi.domain.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.facade.model.MaterialBusinessItemRpcVO;
import com.newzkl.platform.base.biz.content.facade.model.MaterialBusinessPageRpcQuery;

/**
 * 视频素材业务数据出站端口
 */
public interface VideoMaterialBusinessApi {

    /**
     * 查询素材业务分页
     *
     * @param query 已注入供应商归属的分页条件
     * @return 素材业务分页
     */
    Page<MaterialBusinessItemRpcVO> businessPage(MaterialBusinessPageRpcQuery query);
}
