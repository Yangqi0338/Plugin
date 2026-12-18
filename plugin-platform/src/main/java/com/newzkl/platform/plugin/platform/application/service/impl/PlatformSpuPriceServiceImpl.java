package com.newzkl.platform.plugin.platform.application.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.newzkl.platform.base.biz.market.facade.AuthorizedMarketPolicy;
import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.constant.AccountErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 总平台 SPU 价格服务 (platformSalePrice 管理)
 *
 * <p>价格层级：supplyPrice(供货价) ≤ salePrice(渠道价) ≤ platformSalePrice(平台价)</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformSpuPriceServiceImpl implements AuthorizedMarketPolicy {

    private final PlatformSpuDAO platformSpuDAO;

    /**
     * {@inheritDoc}
     */
    @Override
    public void validateAdmission(List<Long> spuIds) {
        if (spuIds.isEmpty()) {
            return;
        }
        var eligible = new HashSet<>(platformSpuDAO.authorizedMarketSpuIds(spuIds, CommonEnum.YesOrNo.YES));
        for (Long spuId : spuIds) {
            if (!eligible.contains(spuId)) {
                throw new BusinessException(SpuErrorCode.AUDIT_STATE, "商品 {} 未通过平台复审或平台定价不完整，无法加入授权市场", spuId);
            }
        }
    }

    /**
     * 统一设置商品全部有效规格的平台销售价
     *
     * @param spuId             商品 ID
     * @param platformSalePrice 不低于各规格渠道价的平台销售价
     */
    @Transactional(rollbackFor = Exception.class)
    public void setPlatformSalePrice(Long spuId, Money platformSalePrice) {
        ThrowsException.isTrue(Money.isNull(platformSalePrice) || !platformSalePrice.greaterThanZero(), AccountErrorCode.PARAM_ERROR, "平台价必须为正数");
        TenantContext.runIgnore(() -> {
            PlatformSpuDO spu = this.requireSpu(spuId);

            // 校验: platformSalePrice >= salePrice (不允许倒价)
            if (!Money.isNull(spu.getSalePrice()) && platformSalePrice.smallerThan(spu.getSalePrice())) {
                ThrowsException.isTrue(true, AccountErrorCode.PARAM_ERROR,
                        "平台价 {} 元不能低于渠道价 {} 元", platformSalePrice, spu.getSalePrice());
            }

            this.applyPrices(spuId, platformSalePrice, null, false);
            log.info("[PlatformSpuPrice] SPU {} 平台价设为 {} 元", spuId, platformSalePrice);
        });
    }

    /**
     * 通过商品复审并确定平台销售价
     *
     * @param spuId   商品 ID
     * @param uniform 统一平台价，与逐规格定价二选一
     * @param prices  按 SKU ID 指定的全部有效规格平台价
     */
    @Transactional(rollbackFor = Exception.class)
    public void approvePrices(Long spuId, Money uniform, Map<Long, Money> prices) {
        this.applyPrices(spuId, uniform, prices, true);
    }

    private void applyPrices(Long spuId, Money uniform, Map<Long, Money> prices, boolean review) {
        ThrowsException.isTrue(Money.isNull(uniform) == (prices == null), BaseErrorCode.PARAM, "请指定统一平台价或逐规格平台价");
        var rows = platformSpuDAO.lockSkuPrices(spuId);
        ThrowsException.isTrue(rows.isEmpty() || (prices != null && prices.size() != rows.size()),
                BaseErrorCode.PARAM, "请为全部有效规格定价");
        Map<Long, Money> changes = new LinkedHashMap<>();
        Money minimum = null;
        for (var row : rows) {
            Money price = prices == null ? uniform : prices.get(row.id());
            ThrowsException.isTrue(Money.isNull(price) || !price.greaterThanZero()
                            || Money.isNull(row.salePrice()) || price.smallerThan(row.salePrice()),
                    BaseErrorCode.PARAM, "SKU {} 平台价缺失、无效或低于渠道价", row.id());
            if (minimum == null || price.smallerThan(minimum)) {
                minimum = price;
            }
            if (!Objects.equals(row.platformSalePrice(), price)) {
                changes.put(row.id(), price);
            }
        }
        int updated = review ? platformSpuDAO.approveReview(spuId, minimum) : platformSpuDAO.update(null,
                new LambdaUpdateWrapper<PlatformSpuDO>().eq(PlatformSpuDO::getId, spuId)
                        .set(PlatformSpuDO::getPlatformSalePrice, minimum));
        ThrowsException.isTrue(updated != 1, SpuErrorCode.AUDIT_STATE);
        changes.forEach((id, price) -> ThrowsException.isTrue(platformSpuDAO.updateSkuPrice(spuId, id, price) != 1,
                SpuErrorCode.AUDIT_STATE));
    }

    /**
     * 设置当前租户的渠道销售价
     *
     * @param spuId     商品 ID
     * @param salePrice 不低于供货价的渠道销售价
     */
    @Transactional(rollbackFor = Exception.class)
    public void setChannelSalePrice(Long spuId, Money salePrice) {
        ThrowsException.isTrue(Money.isNull(salePrice) || !salePrice.greaterThanZero(), AccountErrorCode.PARAM_ERROR, "渠道价必须为正数");
        PlatformSpuDO spu = this.requireSpu(spuId);

        Long tenantId = TenantContext.get();
        ThrowsException.isTrue(tenantId == null || !tenantId.equals(spu.getTenantId()),
                BaseErrorCode.NO_AUTH, "只能设置当前租户的渠道价");
        // 校验: salePrice >= supplyPrice
        if (!Money.isNull(spu.getSupplyPrice()) && salePrice.smallerThan(spu.getSupplyPrice())) {
            ThrowsException.isTrue(true, AccountErrorCode.PARAM_ERROR,
                    "渠道价 {} 元不能低于供货价 {} 元", salePrice, spu.getSupplyPrice());
        }

        platformSpuDAO.update(null, new LambdaUpdateWrapper<PlatformSpuDO>()
                .eq(PlatformSpuDO::getId, spuId)
                .eq(PlatformSpuDO::getTenantId, tenantId)
                .set(PlatformSpuDO::getSalePrice, salePrice));
        log.info("[PlatformSpuPrice] SPU {} 渠道价设为 {} 元", spuId, salePrice);
    }

    /**
     * 查询 SPU 对外展示价格（按请求方身份返回）
     *
     * @param spuId    SPU ID
     * @param clientId null=总平台, 否则=渠道平台
     * @return 展示价格
     */
    public Money queryDisplayPrice(Long spuId, Long clientId) {
        PlatformSpuDO spu = this.requireSpu(spuId);
        if (clientId == null && !Money.isNull(spu.getPlatformSalePrice())) {
            return spu.getPlatformSalePrice();
        }
        return Money.isNull(spu.getSalePrice()) ? Money.ZERO : spu.getSalePrice();
    }

    private PlatformSpuDO requireSpu(Long spuId) {
        PlatformSpuDO spu = platformSpuDAO.selectById(spuId);
        ThrowsException.isTrue(spu == null || spu.getDelFlag() == 1,
                AccountErrorCode.PARAM_ERROR, "SPU 不存在: {}", spuId);
        return spu;
    }
}
