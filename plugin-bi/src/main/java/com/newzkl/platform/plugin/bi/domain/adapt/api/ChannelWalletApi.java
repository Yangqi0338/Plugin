package com.newzkl.platform.plugin.bi.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.dto.ChannelWalletInfo;

/**
 * 渠道商钱包出站端口 (outbound port)
 *
 * <p>钱包类当前值查询(采购金余额/商品席位): 消费侧(应用)只见本端口, 由基础设施层经账户域 facade 实现</p>
 */
public interface ChannelWalletApi {

    /** 查询渠道商钱包当前值(采购金余额/商品席位) */
    ChannelWalletInfo queryWallet(Long accountId, AccountEnum.Identity identity);
}