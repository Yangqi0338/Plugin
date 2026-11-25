package com.newzkl.platform.plugin.scm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.spi.GoodsPalletSpi;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletCategory;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.ApiCategoryVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.facade.SelectListApiReq;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import com.newzkl.platform.plugin.scm.model.PalletCategoryQuery;
import com.newzkl.platform.plugin.scm.model.PalletSpuQuery;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 货盘商品服务
 *
 * <p>走 platform openapi {@link PlatformGateway} 获取商品/分类，直接返回 platform 数据结构</p>
 *
 * @author KC
 */
@Slf4j
@Service
public class PalletGoodsService {

    @Autowired
    private PlatformGateway platformGateway;

    @Autowired
    private GoodsPalletSpi goodsPalletSpi;

    @Autowired
    private SpuRepository spuRepository;

    /**
     * 货盘 SPU 分页
     *
     * @param spuQuery 查询条件
     * @return SPU 分页（platform openapi 结构）
     */
    public Page<ApiSpuDetailVO> palletSpuPage(PalletSpuQuery spuQuery) {
        SelectListApiReq req = new SelectListApiReq();
        req.setPageNo(spuQuery.getPageNo());
        req.setPageSize(spuQuery.getPageSize());
        req.setSpuIdList(spuQuery.getSpuIdList());
        req.setSpuName(spuQuery.getSpuName());
        req.setCategoryId(spuQuery.getCategoryId());
        Page<ApiSpuDetailVO> page = platformGateway.getSpuPage(req);
        if (page == null) {
            return new Page<>(spuQuery.getPageNo(), spuQuery.getPageSize());
        }
        for (ApiSpuDetailVO detail : page.getRecords()) {
            bindExternalIds(detail);
            String outSpuId = detail.getSpu() == null ? null : detail.getSpu().getOutSpuId();
            detail.setChoose(outSpuId != null && spuRepository.spuId(SpuEnum.ChannelType.OUT, outSpuId) != null);
        }
        return page;
    }

    /**
     * 货盘 SPU 详情
     *
     * @param spuQuery 查询条件 (需 outSpuId)
     * @return SPU 详情
     */
    public ApiSpuDetailVO palletSpu(PalletSpuQuery spuQuery) {
        if (spuQuery.getOutSpuId() == null) {
            log.warn("[platform] palletSpu 缺少 outSpuId");
            return null;
        }

        ApiSpuDetailVO detail = platformGateway.getSpuDetail(Long.valueOf(spuQuery.getOutSpuId()));
        bindExternalIds(detail);
        return detail;
    }

    private void bindExternalIds(ApiSpuDetailVO detail) {
        if (detail == null || detail.getSpu() == null || detail.getSpu().getId() == null) {
            return;
        }
        detail.getSpu().setOutSpuId(detail.getSpu().getId().toString());
        detail.getSpu().setId(null);
        CollUtil.emptyIfNull(detail.getSkuList()).forEach(sku -> {
            if (sku.getId() != null) {
                sku.setOutSkuId(sku.getId().toString());
                sku.setId(null);
            }
        });
    }

    /**
     * 货盘分类列表
     *
     * @param categoryQuery 查询条件
     * @return 分类列表
     */
    public List<ApiCategoryVO> palletCategoryList(PalletCategoryQuery categoryQuery) {
        // 复用 GoodsPalletSpi.getCategoryList（返回 PalletCategory），转为 ApiCategoryVO
        List<PalletCategory> palletCategories = goodsPalletSpi.getCategoryList();
        if (CollUtil.isEmpty(palletCategories)) {
            return new ArrayList<>();
        }

        return TransferUtils.transfers(palletCategories, ApiCategoryVO.class);
    }
}
