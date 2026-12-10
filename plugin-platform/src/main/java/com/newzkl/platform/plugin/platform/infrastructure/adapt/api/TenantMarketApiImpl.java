package com.newzkl.platform.plugin.platform.infrastructure.adapt.api;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.newzkl.platform.base.biz.market.facade.MarketRelationFacade;
import com.newzkl.platform.base.biz.market.facade.model.MarketExclusiveCreateRpcReq;
import com.newzkl.platform.base.biz.tenant.domain.adapt.api.TenantMarketApi;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformMarketDAO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformMarketDO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 自营平台租户专属市场出站端口实现
 *
 * <p>市场主数据仍由 biz-market 维护；tenantId 属于平台侧扩展字段，
 * 创建市场后由本实现写入 market 表。</p>
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class TenantMarketApiImpl implements TenantMarketApi {

    private final PlatformMarketDAO platformMarketDAO;

    @RpcReference
    private MarketRelationFacade marketRelationFacade;

    @Override
    public Long createExclusiveMarket(Long tenantId, String marketName, String marketDesc, Long channelId) {
        ThrowsException.isNull(tenantId, BaseErrorCode.PARAM, "租户ID不能为空");

        MarketExclusiveCreateRpcReq req = new MarketExclusiveCreateRpcReq();
        req.setMarketName(marketName);
        req.setMarketDesc(marketDesc);
        req.setChannelId(channelId);
        Long marketId = marketRelationFacade.createExclusiveMarket(req);

        int updated = platformMarketDAO.update(null, Wrappers.lambdaUpdate(PlatformMarketDO.class)
                .eq(PlatformMarketDO::getId, marketId)
                .set(PlatformMarketDO::getTenantId, tenantId));
        ThrowsException.isTrue(updated != 1, BaseErrorCode.NODATA, "租户专属市场创建失败");
        return marketId;
    }
}
