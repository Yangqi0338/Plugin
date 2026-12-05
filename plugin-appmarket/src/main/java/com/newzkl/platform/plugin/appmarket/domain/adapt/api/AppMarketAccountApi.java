package com.newzkl.platform.plugin.appmarket.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAccountBriefDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketChannelRegisterDTO;

import java.util.List;

/**
 * 账号与渠道身份出站端口
 *
 * <p>隔离账号域门面: 渠道身份判定、开户资料读取、渠道身份注册与邀请链查询</p>
 *
 * @author noah
 */
public interface AppMarketAccountApi {

    /**
     * 判断账号是否已具备渠道商身份
     *
     * @param accountId 账号ID
     * @return 已有渠道商身份返回 true
     */
    boolean isChannel(Long accountId);

    /**
     * 查询账号摘要
     *
     * @param accountId 账号ID
     * @param client 所属端
     * @return 账号摘要, 该端无账号返回 null
     */
    AppMarketAccountBriefDTO accountBrief(Long accountId, AccountEnum.Client client);

    /**
     * 注册渠道身份
     *
     * <p>会员经此转渠道商 (策略内落权限并开店), 渠道商经此落门店权限;
     * 显式调用开户能力, 不依赖后台编辑副作用</p>
     *
     * @param register 注册入参
     * @return 注册成功返回 true
     */
    boolean registerChannel(AppMarketChannelRegisterDTO register);

    /**
     * 查询邀请祖先链
     *
     * @param accountId 被邀请账号ID
     * @param maxDepth 最大追溯深度
     * @return 祖先账号ID序列, 按代际升序; 无邀请链返回空列表
     */
    List<Long> inviteChain(Long accountId, Integer maxDepth);
}
