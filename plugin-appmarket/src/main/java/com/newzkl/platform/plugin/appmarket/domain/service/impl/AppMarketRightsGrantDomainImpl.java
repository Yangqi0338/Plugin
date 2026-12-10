package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketAccountApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketStoreApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketIdentityDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketRightsGrantDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.support.AppMarketScopeResolver;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAccountBriefDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDetailConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketChannelRegisterDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardScopeConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRightsConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRightsGrantDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 权益发放领域服务实现
 *
 * <p>支付完成后按应用权益配置发放: 仅活动类应用参与, 多选权益逐项发放, 已持有跳过,
 * 数字门店先判门店再显式开户; 可恢复失败抛出由事件重投重试, 账号资料缺失等永久性失败
 * 记错误日志跳过, 台账唯一键保证幂等</p>
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppMarketRightsGrantDomainImpl implements AppMarketRightsGrantDomain {

    /**
     * 门店默认名称
     */
    private static final String DEFAULT_STORE_NAME = "主营门店";

    private final AppMarketAppRepository appMarketAppRepository;
    private final AppMarketIdentityDomain appMarketIdentityDomain;
    private final AppMarketAccountApi appMarketAccountApi;
    private final AppMarketStoreApi appMarketStoreApi;

    /**
     * 按应用订单发放权益
     *
     * @param appOrder 命中的应用订单 (活动类来源行)
     * @return 本次产生至少一个新授予返回 true, 未配置权益/全部已持有/永久性失败跳过返回 false
     */
    @Override
    public boolean issue(AppMarketAppOrderDTO appOrder) {
        AppMarketAppDTO app = appMarketAppRepository.get(appOrder.getAppId());
        List<AppMarketEnum.RightsType> rightTypes = resolveRightTypes(app, appOrder);
        if (rightTypes.isEmpty()) {
            return false;
        }
        boolean granted = false;
        for (AppMarketEnum.RightsType rightType : rightTypes) {
            if (rightType == AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION) {
                if (!ensureDigitalStore(appOrder)) {
                    continue;
                }
            } else if (appMarketIdentityDomain.has(appOrder.getAccountId(), rightType)) {
                continue;
            }
            if (appMarketIdentityDomain.grant(buildGrant(appOrder, app, rightType))) {
                granted = true;
            }
        }
        return granted;
    }

    /**
     * 解析应用应发放的权益类型
     *
     * <p>权益优先按应用订单支付时的归属作用域快照读取, 历史无快照订单按应用当前配置
     * 解析归属作用域; 未启用权益奖励、权益配置缺失或模板应用均不发放; 模板前端隐藏权益配置,
     * 此处只作为发放规则不参与, 不做配置合法性校验</p>
     *
     * @param app 命中的应用, 可空
     * @param appOrder 应用订单
     * @return 权益类型列表, 不发放返回空列表
     */
    private List<AppMarketEnum.RightsType> resolveRightTypes(AppMarketAppDTO app, AppMarketAppOrderDTO appOrder) {
        if (app == null || app.getAppType() == AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE) {
            return List.of();
        }
        AppMarketRewardScopeConfig scope = appOrder.getScopeSnapshot();
        if (scope == null) {
            AppMarketAppDetailConfig config = app.getDetailConfig();
            if (config == null || CollUtil.isEmpty(config.getRewardScopes())) {
                return List.of();
            }
            scope = AppMarketScopeResolver.resolveConfigScope(config.getRewardScopes());
        }
        if (scope == null || CollUtil.isEmpty(scope.getRewardTypes())
                || !scope.getRewardTypes().contains(AppMarketEnum.RewardType.RIGHT)
                || CollUtil.isEmpty(scope.getRights())) {
            return List.of();
        }
        return scope.getRights().stream().map(AppMarketRightsConfig::getRightType).toList();
    }

    /**
     * 保障数字门店开通 (幂等)
     *
     * <p>已开通跳过; 未开通显式调开户能力——会员经渠道身份注册 (策略内开店),
     * 已有渠道商落门店权限后显式开店; 开户在本地事务外先执行, 可恢复失败抛出留待事件重投;
     * 账号资料缺失属永久性失败, 记录错误日志跳过发放, 不重试不落台账</p>
     *
     * @param appOrder 命中的应用订单
     * @return 门店已就绪返回 true; 账号资料缺失等永久性失败返回 false (已记录错误日志)
     */
    private boolean ensureDigitalStore(AppMarketAppOrderDTO appOrder) {
        Long accountId = appOrder.getAccountId();
        if (appMarketStoreApi.storeExists(accountId)) {
            return true;
        }
        boolean channel = appMarketAccountApi.isChannel(accountId);
        AppMarketAccountBriefDTO brief = appMarketAccountApi.accountBrief(accountId,
                channel ? AccountEnum.Client.CHANNEL : AccountEnum.Client.USER);
        if (brief == null || StrUtil.isBlank(brief.getPhone())) {
            log.error("[appmarket][rights] 账号资料缺失无法开通数字门店, 跳过发放待人工处理, orderId={}, appId={}, accountId={}",
                    appOrder.getOrderId(), appOrder.getAppId(), accountId);
            return false;
        }
        String storeName = StrUtil.blankToDefault(brief.getNickname(), DEFAULT_STORE_NAME);
        AppMarketChannelRegisterDTO register = new AppMarketChannelRegisterDTO();
        register.setAccountId(accountId);
        register.setIdentity(channel ? AccountEnum.Identity.CHANNEL : AccountEnum.Identity.MEMBER);
        register.setStoreName(storeName);
        register.setContactName(storeName);
        register.setContactPhone(brief.getPhone());
        ThrowsException.isFalse(appMarketAccountApi.registerChannel(register),
                BaseErrorCode.CUSTOM, "数字门店开户失败");
        if (channel) {
            ThrowsException.isFalse(appMarketStoreApi.openStore(accountId, storeName),
                    BaseErrorCode.CUSTOM, "数字门店开店失败");
        }
        return true;
    }

    /**
     * 组装权益发放台账
     *
     * @param appOrder 命中的应用订单
     * @param app 命中的应用
     * @param rightType 权益类型
     * @return 发放台账
     */
    private AppMarketRightsGrantDTO buildGrant(AppMarketAppOrderDTO appOrder, AppMarketAppDTO app,
                                               AppMarketEnum.RightsType rightType) {
        AppMarketRightsGrantDTO grant = new AppMarketRightsGrantDTO();
        grant.setAccountId(appOrder.getAccountId());
        grant.setRightType(rightType);
        grant.setSourceAppType(app.getAppType());
        grant.setSourceAppId(app.getId());
        grant.setOrderId(appOrder.getOrderId());
        grant.setSource(AppMarketEnum.GrantSource.APP_RIGHTS);
        return grant;
    }
}
