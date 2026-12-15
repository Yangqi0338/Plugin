package com.newzkl.platform.plugin.platform.application.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.constant.AccountErrorCode;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
public class PlatformSpuPriceServiceImpl {

    private final PlatformSpuDAO platformSpuDAO;

    /**
     * 设置平台销售价 (总平台专属)
     */
    @Transactional(rollbackFor = Exception.class)
    public void setPlatformSalePrice(Long spuId, long platformSalePrice) {
        ThrowsException.isTrue(platformSalePrice <= 0, AccountErrorCode.PARAM_ERROR, "平台价必须为正数");
        TenantContext.runIgnore(() -> {
            PlatformSpuDO spu = requireSpu(spuId);

            // 校验: platformSalePrice >= salePrice (不允许倒价)
            if (spu.getSalePrice() != null && platformSalePrice < spu.getSalePrice().getCent()) {
                ThrowsException.isTrue(true, AccountErrorCode.PARAM_ERROR,
                        "平台价 {} 分不能低于渠道价 {} 分", platformSalePrice, spu.getSalePrice().getCent());
            }

            platformSpuDAO.update(null, new LambdaUpdateWrapper<PlatformSpuDO>()
                    .eq(PlatformSpuDO::getId, spuId)
                    .set(PlatformSpuDO::getPlatformSalePrice, Money.of(platformSalePrice)));
            log.info("[PlatformSpuPrice] SPU {} 平台价设为 {} 分", spuId, platformSalePrice);
        });
    }

    /**
     * 渠道平台设置渠道销售价 (salePrice)
     */
    @Transactional(rollbackFor = Exception.class)
    public void setChannelSalePrice(Long spuId, long salePrice) {
        ThrowsException.isTrue(salePrice <= 0, AccountErrorCode.PARAM_ERROR, "渠道价必须为正数");
        PlatformSpuDO spu = requireSpu(spuId);

        Long tenantId = TenantContext.get();
        ThrowsException.isTrue(tenantId == null || !tenantId.equals(spu.getTenantId()),
                BaseErrorCode.NO_AUTH, "只能设置当前租户的渠道价");
        // 校验: salePrice >= supplyPrice
        if (spu.getSupplyPrice() != null && salePrice < spu.getSupplyPrice().getCent()) {
            ThrowsException.isTrue(true, AccountErrorCode.PARAM_ERROR,
                    "渠道价 {} 分不能低于供货价 {} 分", salePrice, spu.getSupplyPrice().getCent());
        }

        platformSpuDAO.update(null, new LambdaUpdateWrapper<PlatformSpuDO>()
                .eq(PlatformSpuDO::getId, spuId)
                .eq(PlatformSpuDO::getTenantId, tenantId)
                .set(PlatformSpuDO::getSalePrice, Money.of(salePrice)));
        log.info("[PlatformSpuPrice] SPU {} 渠道价设为 {} 分", spuId, salePrice);
    }

    /**
     * 查询 SPU 对外展示价格（按请求方身份返回）
     *
     * @param spuId    SPU ID
     * @param clientId null=总平台, 否则=渠道平台
     * @return 展示价格 (分)
     */
    public long queryDisplayPrice(Long spuId, Long clientId) {
        PlatformSpuDO spu = requireSpu(spuId);
        if (clientId == null) {
            return spu.getPlatformSalePrice() != null ? spu.getPlatformSalePrice().getCent()
                    : (spu.getSalePrice() != null ? spu.getSalePrice().getCent() : 0L);
        }
        return spu.getSalePrice() != null ? spu.getSalePrice().getCent() : 0L;
    }

    private PlatformSpuDO requireSpu(Long spuId) {
        PlatformSpuDO spu = platformSpuDAO.selectById(spuId);
        ThrowsException.isTrue(spu == null || spu.getDelFlag() == 1,
                AccountErrorCode.PARAM_ERROR, "SPU 不存在: {}", spuId);
        return spu;
    }
}
