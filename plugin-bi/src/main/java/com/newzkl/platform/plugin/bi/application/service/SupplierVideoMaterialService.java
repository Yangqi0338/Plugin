package com.newzkl.platform.plugin.bi.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierVideoMaterialOverviewReq;
import com.newzkl.platform.plugin.bi.model.query.SupplierVideoMaterialQuery;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierVideoMaterialItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierVideoMaterialOverviewRes;

/**
 * 供应商视频素材统计应用服务
 */
public interface SupplierVideoMaterialService {

    /**
     * 查询素材经营总览
     *
     * @param req 统计周期
     * @return 素材经营总览
     */
    SupplierVideoMaterialOverviewRes overview(SupplierVideoMaterialOverviewReq req);

    /**
     * 查询素材业务分页并叠加累计统计
     *
     * @param accountId 账号id
     * @param req 素材业务分页条件
     * @return 素材统计分页
     */
    Page<SupplierVideoMaterialItemRes> page(Long accountId, SupplierVideoMaterialQuery req);
}
