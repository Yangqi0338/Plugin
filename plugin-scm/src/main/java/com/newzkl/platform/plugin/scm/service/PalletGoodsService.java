package com.newzkl.platform.plugin.scm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletSpuQuery;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import com.newzkl.platform.plugin.openapi.platform.model.SpuPageReq;
import com.newzkl.platform.plugin.openapi.platform.model.SpuSelectReq;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 货盘商品服务
 *
 * <p>走 platform openapi {@link PlatformGateway} 获取商品/分类，直接返回 platform 数据结构</p>
 *
 * @author KC
 */
@Slf4j
@Service("scmPalletGoodsService")
public class PalletGoodsService {

    @Autowired
    private PlatformGateway platformGateway;

    @Autowired
    private SpuRepository spuRepository;

    /**
     * 货盘 SPU 分页
     *
     * @param spuQuery 查询条件
     * @return SPU 分页（platform openapi 结构）
     * @throws BusinessException 平台货盘查询失败
     */
    public Page<ApiSpuDetailVO> palletSpuPage(PalletSpuQuery spuQuery) {
        SpuPageReq req = new SpuPageReq();
        req.setPageNo(spuQuery.getPageNo());
        req.setPageSize(spuQuery.getPageSize());
        req.setSpuIdList(spuQuery.getSpuIdList());
        req.setName(StrUtil.blankToDefault(spuQuery.getSpuName(), spuQuery.getName()));
        req.setCategoryId(spuQuery.getCategoryId());
        Page<ApiSpuDetailVO> page = platformGateway.getSupplierSpuPage(req);
        if (page == null) {
            throw new BusinessException(BaseErrorCode.REMOTE, "查询平台货盘商品失败，请稍后重试");
        }
        page.getRecords().forEach(this::bindPalletGoods);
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
        this.bindPalletGoods(detail);
        return detail;
    }

    private void bindPalletGoods(ApiSpuDetailVO detail) {
        if (detail == null || detail.getSpu() == null) {
            return;
        }
        PalletGoodsService.bindExternalIds(detail);
        String outSpuId = detail.getSpu().getOutSpuId();
        detail.setChoose(outSpuId != null && spuRepository.spuId(
                SpuEnum.ChannelType.OUT, outSpuId, PlatformTypeEnum.LE_TAI) != null);
    }

    /**
     * 查询当前租户供应商待审核商品
     *
     * @param request 分页筛选条件
     * @return 待审核商品分页
     */
    public Page<ApiSpuDetailVO> supplierPendingSpuPage(SpuPageReq request) {
        throw new UnsupportedOperationException("供应商待审核商品接口需要通过 platform OpenAPI 调用");
    }

    /**
     * 查询当前租户自有供应商和授权商品
     *
     * @param request 分页筛选条件
     * @return 可选商品分页
     */
    public Page<ApiSpuDetailVO> supplierSpuPage(SpuPageReq request) {
        throw new UnsupportedOperationException("供应商商品接口需要通过 platform OpenAPI 调用");
    }

    /**
     * 将商品加入当前渠道选品
     *
     * @param request 商品 SPU ID 集合
     * @return 是否成功
     */
    public Boolean selectSupplierSpus(SpuSelectReq request) {
        throw new UnsupportedOperationException("选品接口需要通过 platform OpenAPI 调用");
    }

    /**
     * 将乐态原始商品与规格 ID 转为本地外部标识
     *
     * @param detail 远端商品详情
     */
    public static void bindExternalIds(ApiSpuDetailVO detail) {
        if (detail == null || detail.getSpu() == null || detail.getSpu().getId() == null) {
            return;
        }
        detail.getSpu().setPlatformType(PlatformTypeEnum.LE_TAI);
        detail.getSpu().setOutSpuId(detail.getSpu().getId().toString());
        detail.getSpu().setId(null);
        CollUtil.emptyIfNull(detail.getSkuList()).forEach(sku -> {
            if (sku.getId() != null) {
                sku.setOutSkuId(sku.getId().toString());
                sku.setId(null);
            }
        });
    }
}
