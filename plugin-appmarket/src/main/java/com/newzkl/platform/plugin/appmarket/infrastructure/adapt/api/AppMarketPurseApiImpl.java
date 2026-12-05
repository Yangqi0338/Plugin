package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAlterRpcReq;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketPurseApi;
import org.springframework.stereotype.Service;

/**
 * 钱包入账出站端口实现
 *
 * @author noah
 */
@Service("appMarketPurseApi")
public class AppMarketPurseApiImpl implements AppMarketPurseApi {

    @RpcReference
    private PurseFacade purseFacade;

    /**
     * 钱包收益入账
     *
     * @param bizNo 业务单号 (计划记录号, 幂等键)
     * @param accountId 受益账号ID
     * @param purseType 钱包科目
     * @param alterType 动账类型
     * @param amount 入账金额
     */
    @Override
    public void purseAdd(String bizNo, Long accountId, PurseEnum.Type purseType, PurseEnum.AlterType alterType, Money amount) {
        PurseAlterRpcReq req = new PurseAlterRpcReq();
        req.setBizNo(bizNo);
        req.setAccountId(accountId);
        // 应用市场奖励受益人只会是 C 端会员
        req.setIdentity(AccountEnum.Identity.MEMBER);
        req.setPurseType(purseType);
        req.setAlterType(alterType);
        req.setAmount(Money.isNull(amount) ? Money.ZERO : amount);
        req.setRemark("应用市场奖励入账: " + bizNo);
        purseFacade.purseAdd(req);
    }
}
