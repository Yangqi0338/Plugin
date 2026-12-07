package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.InviteChainRpcQuery;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.facade.ChannelRegisterReq;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketAccountApi;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAccountBriefDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketChannelRegisterDTO;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 账号与渠道身份出站端口实现
 *
 * @author noah
 */
@Service("appMarketAccountApi")
public class AppMarketAccountApiImpl implements AppMarketAccountApi {

    @RpcReference
    private AccountFacade accountFacade;

    /**
     * 判断账号是否已具备渠道商身份
     *
     * @param accountId 账号ID
     * @return 已有渠道商身份返回 true
     */
    @Override
    public boolean isChannel(Long accountId) {
        return accountFacade.accountInfo(AccountIdRpcQuery.of(AccountEnum.Client.CHANNEL, accountId)) != null;
    }

    /**
     * 查询账号摘要
     *
     * @param accountId 账号ID
     * @param client 所属端
     * @return 账号摘要, 该端无账号返回 null
     */
    @Override
    public AppMarketAccountBriefDTO accountBrief(Long accountId, AccountEnum.Client client) {
        AccountGroupVO account = accountFacade.accountInfo(AccountIdRpcQuery.of(client, accountId));
        if (account == null) {
            return null;
        }
        AppMarketAccountBriefDTO brief = new AppMarketAccountBriefDTO();
        brief.setNickname(account.getNickname());
        brief.setHead(account.getHead());
        brief.setPhone(account.getPhone());
        return brief;
    }

    /**
     * 注册渠道身份
     *
     * <p>会员经此转渠道商 (策略内落权限并开店), 渠道商经此落门店权限;
     * 显式调用开户能力, 不依赖后台编辑副作用</p>
     *
     * @param register 注册入参
     * @return 注册成功返回 true
     */
    @Override
    public boolean registerChannel(AppMarketChannelRegisterDTO register) {
        ChannelRegisterReq req = new ChannelRegisterReq();
        req.setAccountId(register.getAccountId());
        req.setIdentity(register.getIdentity());
        req.setStorePermission(CommonEnum.YesOrNo.YES);
        req.setStoreName(register.getStoreName());
        req.setContactName(register.getContactName());
        req.setContactPhone(register.getContactPhone());
        return accountFacade.registerChannel(req);
    }

    /**
     * 查询邀请祖先链
     *
     * @param accountId 被邀请账号ID
     * @param maxDepth 最大追溯深度
     * @return 祖先账号ID序列, 按代际升序; 无邀请链返回空列表
     */
    @Override
    public List<Long> inviteChain(Long accountId, Integer maxDepth) {
        List<Long> chain = accountFacade.inviteChain(InviteChainRpcQuery.of(accountId, maxDepth));
        return chain == null ? List.of() : chain;
    }
}
