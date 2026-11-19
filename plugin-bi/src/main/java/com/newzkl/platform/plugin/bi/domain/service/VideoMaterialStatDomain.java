package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.dto.VideoMaterialStatInfo;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierVideoMaterialOverviewRes;

import java.util.List;
import java.util.Map;

/**
 * 视频素材统计领域
 */
public interface VideoMaterialStatDomain {

    /**
     * 查询供应商近七天或三十天总览
     *
     * @param supplierId 供应商账号
     * @param days 统计天数
     * @return 总览统计
     */
    SupplierVideoMaterialOverviewRes overview(Long supplierId, int days);

    /**
     * 批量查询素材累计统计
     *
     * @param supplierId 供应商账号
     * @param materialIds 素材主键列表
     * @return 每个素材的统计，无数据补零
     */
    Map<Long, VideoMaterialStatInfo> materialStats(Long supplierId, List<Long> materialIds);
}
