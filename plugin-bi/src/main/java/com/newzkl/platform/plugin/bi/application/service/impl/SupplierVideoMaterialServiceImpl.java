package com.newzkl.platform.plugin.bi.application.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.material.MaterialDomain;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.res.MaterialBizRes;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.plugin.bi.action.config.BiProperties;
import com.newzkl.platform.plugin.bi.application.service.SupplierVideoMaterialService;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.service.VideoMaterialStatDomain;
import com.newzkl.platform.plugin.bi.model.dto.VideoMaterialStatInfo;
import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierVideoMaterialOverviewReq;
import com.newzkl.platform.plugin.bi.model.query.SupplierVideoMaterialQuery;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierVideoMaterialItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierVideoMaterialOverviewRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 供应商视频素材统计应用服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierVideoMaterialServiceImpl implements SupplierVideoMaterialService {

    private final VideoMaterialStatDomain statDomain;

    private final MaterialDomain materialDomain;

    @Override
    public SupplierVideoMaterialOverviewRes overview(SupplierVideoMaterialOverviewReq req) {
        int days = req == null || req.getDays() == null ? 7 : req.getDays();
        Long supplierId = SecurityUtils.getAccountId();
        if (supplierId == null) {
            log.warn("[BI][supplier] 视频素材总览缺少登录账号, fail-closed");
            return statDomain.overview(null, days);
        }
        String key = "bi:supplier:video-material:overview:" + supplierId + ":" + days;
        return BiCache.getOrSet(key, BiProperties.supplierCacheTtl, () -> statDomain.overview(supplierId, days));
    }

    @Override
    public Page<SupplierVideoMaterialItemRes> page(SupplierVideoMaterialQuery req) {
        Long supplierId = SecurityUtils.getAccountId();
        if (supplierId == null) {
            log.warn("[BI][supplier] 视频素材分页缺少登录账号, fail-closed");
            return new Page<>();
        }
        MaterialQuery query = TransferUtils.transfer(req, MaterialQuery.class);
        query.setMediaType(MaterialEnum.MediaType.VIDEO);
        query.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        query.setMaterialNo(req.getMaterialNo());
        Page<MaterialBizRes> source = materialDomain.businessPage(supplierId, query);
        List<Long> materialIds = source.getRecords().stream().map(MaterialBizRes::getId).toList();
        Map<Long, VideoMaterialStatInfo> stats = statDomain.materialStats(supplierId, materialIds);
        return TransferUtils.transferPage(source, item -> {
            SupplierVideoMaterialItemRes target = TransferUtils.transfer(item, SupplierVideoMaterialItemRes.class);
            target.setStatistics(stats.getOrDefault(item.getId(), new VideoMaterialStatInfo()));
            return target;
        });
    }
}
