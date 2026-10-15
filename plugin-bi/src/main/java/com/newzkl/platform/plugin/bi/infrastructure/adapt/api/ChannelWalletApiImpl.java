package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO;
import com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.bi.domain.adapt.api.ChannelWalletApi;
import com.newzkl.platform.plugin.bi.model.dto.ChannelWalletInfo;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 渠道商钱包出站端口实现
 *
 * <p>经账户域 {@link PurseFacade}(基础层实现) 实时取钱包当前值, 按当前登录身份查采购金余额/商品席位</p>
 */
@Component
public class ChannelWalletApiImpl implements ChannelWalletApi {

    @RpcReference
    private PurseFacade purseFacade;

    @Override
    public ChannelWalletInfo queryWallet(Long accountId, AccountEnum.Identity identity) {
        ChannelWalletInfo info = new ChannelWalletInfo();
        AccountPurseRpcQuery query = new AccountPurseRpcQuery();
        query.setAccountId(accountId);
        query.setIdentity(identity);
        query.setPurseTypeList(List.of(PurseEnum.Type.PURCHASE, PurseEnum.Type.GOODS_SEAT));
        List<PurseBalanceRpcVO> purses = purseFacade.queryAccountPurse(query);
        for (PurseBalanceRpcVO p : purses) {
            if (p.getPurseType() == PurseEnum.Type.PURCHASE && p.getAmount() != null) {
                info.setPurchaseBalance(p.getAmount());
            } else if (p.getPurseType() == PurseEnum.Type.GOODS_SEAT && p.getTotalAmount() != null) {
                // 席位按分数值存储, total_amount(分)=席位累计数, 取 cent 还原
                info.setSeatTotal((int) p.getTotalAmount().getCent());
            }
        }
        return info;
    }
}