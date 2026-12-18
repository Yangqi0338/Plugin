package com.newzkl.platform.plugin.platform.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.facade.AccountConfigFacade;
import com.newzkl.platform.base.common.ddd.facade.ChargeConfigChannelReq;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import com.newzkl.platform.base.biz.market.facade.MarketRelationFacade;
import com.newzkl.platform.base.biz.market.facade.model.MarketExclusiveCreateRpcReq;
import com.newzkl.platform.base.biz.tenant.domain.adapt.api.TenantMarketApi;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

/**
 * 自营平台租户专属市场出站端口实现
 *
 * <p>专属市场通过 market_relation 绑定租户渠道账号，渠道已具备数据隔离，
 * 不再额外维护 market.tenant_id。</p>
 *
 * @author KC
 */
@Component
public class TenantMarketApiImpl implements TenantMarketApi {

    @RpcReference
    private MarketRelationFacade marketRelationFacade;

    @RpcReference
    private AccountConfigFacade accountConfigFacade;

    @Override
    public Long createExclusiveMarket(Long tenantId, String marketName, String marketDesc, Long channelId) {
        ThrowsException.isNull(tenantId, BaseErrorCode.PARAM, "租户ID不能为空");

        MarketExclusiveCreateRpcReq req = new MarketExclusiveCreateRpcReq();
        req.setMarketName(marketName);
        req.setMarketDesc(marketDesc);
        req.setChannelId(channelId);
        Long marketId = marketRelationFacade.createExclusiveMarket(req);
        // 此时租户与渠道的关联已经保存，覆盖开户时的内部渠道默认值，保留服务费配置。
        ChargeConfigChannelReq config = new ChargeConfigChannelReq();
        config.setChannelId(channelId);
        config.setPalletScope(ChannelEnum.PalletScope.BIND_EXCLUSIVE_MARKET);
        accountConfigFacade.saveChannelChargeConfig(config);
        return marketId;
    }
}
