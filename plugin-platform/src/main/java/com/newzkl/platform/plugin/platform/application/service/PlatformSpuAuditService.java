package com.newzkl.platform.plugin.platform.application.service;

import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import com.newzkl.platform.plugin.platform.model.req.PlatformSpuAuditPassReq;
import com.newzkl.platform.plugin.platform.model.res.PlatformSpuAuditDetailRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * 平台 SPU 审核服务
 *
 * <p>本地和签名渠道共用初审。平台复审只维护平台价格和复审结果。</p>
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class PlatformSpuAuditService {

    private final PlatformSpuDAO platformSpuDAO;
    private final SpuDomain spuDomain;
    private final GoodsQueryService goodsQueryService;

    /** 复用完整商品详情，另取平台独有的定价和归属信息。 */
    public PlatformSpuAuditDetailRes detail(Long spuId) {
        var spu = requireReview(spuId);
        var detail = TransferUtils.transfer(requireSpuVO(spuId), PlatformSpuAuditDetailRes.class);
        detail.setTenantId(spu.getTenantId());
        detail.setPlatformSalePrice(spu.getPlatformSalePrice());
        detail.setPlatformAuditFlag(spu.getPlatformAuditFlag() == null ? CommonEnum.YesOrNo.NO : spu.getPlatformAuditFlag());
        return detail;
    }

    /** 初审通过，SKU 定价来自所属租户。 */
    @Transactional(rollbackFor = Exception.class)
    public void firstPass(Long spuId, Map<Long, String> skuSalePriceMap) {
        spuDomain.spuAuditSuccess(requireSpuVO(spuId), skuSalePriceMap == null ? Map.of() : skuSalePriceMap);
    }

    /** 初审拒绝，重复操作由商品域的审核状态 CAS 拦截。 */
    @Transactional(rollbackFor = Exception.class)
    public void firstReject(Long spuId, String reason) {
        spuDomain.spuAuditFail(requireSpuVO(spuId), reason);
    }

    /** 平台复审通过，平台价与审核结果在同一次条件更新中生效。 */
    public void pass(PlatformSpuAuditPassReq request) {
        Long price = request.getPlatformSalePrice();
        ThrowsException.isTrue(price == null || price <= 0, BaseErrorCode.PARAM, "平台价必须为正数");
        var spu = requireReview(request.getSpuId());
        ThrowsException.isTrue(spu.getSalePrice() != null && price < spu.getSalePrice().getCent(),
                BaseErrorCode.PARAM, "平台价不能低于渠道价");
        int updated = platformSpuDAO.approveReview(request.getSpuId(), Money.of(price));
        ThrowsException.isTrue(updated != 1, SpuErrorCode.AUDIT_STATE);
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
