package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.bi.domain.adapt.api.ChannelWalletApi;
import com.newzkl.platform.plugin.bi.model.dto.ChannelWalletInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 渠道商钱包出站端口实现
 *
 * <p>直查账户域钱包, 按当前登录身份取采购金余额与商品席位</p>
 */
@Component
@RequiredArgsConstructor
public class ChannelWalletApiImpl implements ChannelWalletApi {

    private final AccountPurseDomain accountPurseDomain;

    @Override
    public ChannelWalletInfo queryWallet(Long accountId, AccountEnum.Identity identity) {
        ChannelWalletInfo info = new ChannelWalletInfo();
        PurseEnum.User accountType = PurseEnum.User.getByRole(identity);
        if (accountType == null) {
            return info;
        }
        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountId(accountId);
        query.setAccountType(accountType);
        query.setPurseTypeList(List.of(PurseEnum.Type.PURCHASE, PurseEnum.Type.GOODS_SEAT));
        query.resetQueryList();
        List<AccountPurseVO> purses = accountPurseDomain.queryAccountPurse(query);
        for (AccountPurseVO purse : purses) {
            if (purse.getPurseType() == PurseEnum.Type.PURCHASE && purse.getAmount() != null) {
                info.setPurchaseBalance(purse.getAmount());
            } else if (purse.getPurseType() == PurseEnum.Type.GOODS_SEAT && purse.getTotalAmount() != null) {
                // 席位按分数值存储, total_amount(分)=席位累计数, 取 cent 还原
                info.setSeatTotal((int) purse.getTotalAmount().getCent());
            }
        }
        return info;
    }
}
