package com.newzkl.platform.plugin.platform.application.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import com.newzkl.platform.plugin.platform.model.req.PlatformSpuAuditPageReq;
import com.newzkl.platform.plugin.platform.model.req.PlatformSpuAuditPassReq;
import com.newzkl.platform.plugin.platform.model.req.PlatformSpuAuditRejectReq;
import com.newzkl.platform.plugin.platform.model.res.PlatformSpuAuditRes;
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

    /**
     * 平台待审核 SPU 分页
     *
     * @param request          分页条件
     * @return 待审核分页
     */
    public Page<PlatformSpuAuditRes> pendingPage(PlatformSpuAuditPageReq request) {
        if (request.getPageNo() == null || request.getPageNo() < 1
                || request.getPageSize() == null || request.getPageSize() < 1) {
            request.reset();
        }
        return TenantContext.callIgnore(() -> {
            LambdaQueryWrapper<PlatformSpuDO> wrapper = new LambdaQueryWrapper<PlatformSpuDO>()
                    .eq(PlatformSpuDO::getAuditState, AuditEnum.State.SUCCESS)
                    .eq(PlatformSpuDO::getPlatformAuditState, AuditEnum.State.AUDITING);
            if (StrUtil.isNotBlank(request.getName())) {
                wrapper.like(PlatformSpuDO::getName, request.getName());
            }
            if (request.getCategoryId() != null) {
                wrapper.eq(PlatformSpuDO::getCategoryId, request.getCategoryId());
            }
            wrapper.orderByDesc(PlatformSpuDO::getCreateTime);
            Page<PlatformSpuDO> source = platformSpuDAO.selectPage(
                    new Page<>(request.getPageNo(), request.getPageSize()), wrapper);
            Page<PlatformSpuAuditRes> target = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
            target.setRecords(source.getRecords().stream()
                    .map(item -> TransferUtils.transfer(item, PlatformSpuAuditRes.class))
                    .toList());
            return target;
        });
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
        TenantContext.runIgnore(() -> {
            Long price = request.getPlatformSalePrice();
            ThrowsException.isTrue(price == null || price <= 0, BaseErrorCode.PARAM, "平台价必须为正数");
            PlatformSpuDO spu = requireSpu(request.getSpuId());
            ThrowsException.isTrue(spu.getSalePrice() != null && price < spu.getSalePrice().getCent(),
                    BaseErrorCode.PARAM, "平台价不能低于渠道价");
            Money platformPrice = Money.of(price);
            updateReview(pendingReview(request.getSpuId())
                    .and(p -> p.isNull(PlatformSpuDO::getSalePrice).or().le(PlatformSpuDO::getSalePrice, platformPrice))
                    .set(PlatformSpuDO::getPlatformSalePrice, platformPrice)
                    .set(PlatformSpuDO::getPlatformAuditState, AuditEnum.State.SUCCESS)
                    .set(PlatformSpuDO::getPlatformAuditFlag, CommonEnum.YesOrNo.YES)
                    .set(PlatformSpuDO::getPlatformAuditReason, null));
        });
    }

    /** 复审拒绝不改变初审结果、上架状态和商品位。 */
    public void reject(PlatformSpuAuditRejectReq request) {
        TenantContext.runIgnore(() -> updateReview(pendingReview(request.getSpuId())
                .set(PlatformSpuDO::getPlatformAuditState, AuditEnum.State.FAIL)
                .set(PlatformSpuDO::getPlatformAuditFlag, CommonEnum.YesOrNo.NO)
                .set(PlatformSpuDO::getPlatformAuditReason, request.getReason())));
    }

    private LambdaUpdateWrapper<PlatformSpuDO> pendingReview(Long spuId) {
        return new LambdaUpdateWrapper<PlatformSpuDO>()
                .eq(PlatformSpuDO::getId, spuId)
                .eq(PlatformSpuDO::getAuditState, AuditEnum.State.SUCCESS)
                .eq(PlatformSpuDO::getPlatformAuditState, AuditEnum.State.AUDITING);
    }

    private void updateReview(LambdaUpdateWrapper<PlatformSpuDO> update) {
        ThrowsException.isTrue(platformSpuDAO.update(null, update) != 1, SpuErrorCode.AUDIT_STATE);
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
    private PlatformSpuDO requireSpu(Long spuId) {
        PlatformSpuDO spu = platformSpuDAO.selectById(spuId);
        ThrowsException.isNull(spu, BaseErrorCode.NODATA, "SPU 不存在");
        return spu;
    }
}
