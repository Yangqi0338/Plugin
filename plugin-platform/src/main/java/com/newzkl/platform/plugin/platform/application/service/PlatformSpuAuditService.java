package com.newzkl.platform.plugin.platform.application.service;

import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.platform.application.service.impl.PlatformSpuPriceServiceImpl;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import com.newzkl.platform.plugin.platform.model.req.PlatformSpuAuditPassReq;
import com.newzkl.platform.plugin.platform.model.res.PlatformSpuAuditDetailRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 平台 SPU 审核服务
 *
 * <p>平台复审仅确定平台销售价和复审结果</p>
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class PlatformSpuAuditService {

    private final PlatformSpuDAO platformSpuDAO;
    private final SpuDomain spuDomain;
    private final GoodsQueryService goodsQueryService;
    private final PlatformSpuPriceServiceImpl priceService;

    /**
     * 查询客户商品复审详情
     *
     * @param spuId 商品 ID
     * @return 包含商品归属和各规格平台价的复审详情
     */
    public PlatformSpuAuditDetailRes detail(Long spuId) {
        var spu = this.requireReview(spuId);
        var detail = TransferUtils.transfer(this.requireSpuVO(spuId), PlatformSpuAuditDetailRes.class);
        detail.setTenantId(spu.getTenantId());
        detail.setPlatformSalePrice(spu.getPlatformSalePrice());
        detail.setPlatformAuditFlag(spu.getPlatformAuditFlag() == null ? CommonEnum.YesOrNo.NO : spu.getPlatformAuditFlag());
        if (detail.getSkuList() != null && !detail.getSkuList().isEmpty()) {
            var prices = platformSpuDAO.skuPrices(List.of(spuId));
            detail.setSkuList(detail.getSkuList().stream().<SkuVO>map(sku -> {
                var item = TransferUtils.transfer(sku, PlatformSpuAuditDetailRes.Sku.class);
                item.setPlatformSalePrice(prices.isEmpty() ? spu.getPlatformSalePrice() : prices.get(sku.getId()));
                return item;
            }).toList());
        }
        return detail;
    }

    /**
     * 通过商品初审
     *
     * @param spuId           商品 ID
     * @param skuSalePriceMap 所属租户指定的规格销售价
     */
    @Transactional(rollbackFor = Exception.class)
    public void firstPass(Long spuId, Map<Long, String> skuSalePriceMap) {
        spuDomain.spuAuditSuccess(this.requireSpuVO(spuId), skuSalePriceMap == null ? Map.of() : skuSalePriceMap);
    }

    /**
     * 拒绝商品初审
     *
     * @param spuId  商品 ID
     * @param reason 拒绝原因
     */
    @Transactional(rollbackFor = Exception.class)
    public void firstReject(Long spuId, String reason) {
        spuDomain.spuAuditFail(this.requireSpuVO(spuId), reason);
    }

    /**
     * 通过客户商品平台复审
     *
     * @param request 商品及平台定价
     */
    @Transactional(rollbackFor = Exception.class)
    public void pass(PlatformSpuAuditPassReq request) {
        var spu = this.requireReview(request.getSpuId());
        Money price = request.getPlatformSalePrice();
        ThrowsException.isTrue(!Money.isNull(price) && !Money.isNull(spu.getSalePrice())
                        && price.smallerThan(spu.getSalePrice()),
                BaseErrorCode.PARAM, "平台价不能低于渠道价");
        priceService.approvePrices(request.getSpuId(), price, request. getSkuPlatformSalePriceJson());
    }

    /**
     * 按 ID 取 SPU 视图
     *
     * @param spuId SPU ID
     * @return SPU 视图
     */
    private SpuVO requireSpuVO(Long spuId) {
        SpuVO spuVO = goodsQueryService.spuVO(spuId, true);
        ThrowsException.isNull(spuVO, BaseErrorCode.NODATA, "SPU 不存在");
        return spuVO;
    }

    /**
     * 按 ID 取 SPU
     *
     * @param spuId SPU ID
     * @return SPU
     */
    private PlatformSpuDO requireReview(Long spuId) {
        PlatformSpuDO spu = platformSpuDAO.selectReview(spuId);
        ThrowsException.isNull(spu, BaseErrorCode.NODATA, "客户商品不存在或初审未通过");
        return spu;
    }
}
