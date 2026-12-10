package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketAccountApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketStoreApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketIdentityDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAccountBriefDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDetailConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketChannelRegisterDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardScopeConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRightsConfig;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 权益发放编排测试
 *
 * <p>仅活动类来源应用且配置权益时发放; 已持有重购跳过; 数字门店先判门店再显式开户,
 * 开户失败留待重试不落台账</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("权益发放编排")
class AppMarketRightsGrantDomainTest {

    /** 账号ID */
    private static final Long ACCOUNT_ID = 1001L;
    /** 活动应用ID */
    private static final Long APP_ID = 88L;
    /** 订单ID */
    private static final Long ORDER_ID = 7001L;
    /** 手机号 */
    private static final String PHONE = "13800000000";
    /** 昵称 */
    private static final String NICKNAME = "测试会员";

    @Mock
    private AppMarketAppRepository appMarketAppRepository;
    @Mock
    private AppMarketIdentityDomain appMarketIdentityDomain;
    @Mock
    private AppMarketAccountApi appMarketAccountApi;
    @Mock
    private AppMarketStoreApi appMarketStoreApi;

    @InjectMocks
    private AppMarketRightsGrantDomainImpl appMarketRightsGrantDomain;

    @BeforeEach
    void setUp() {
        when(appMarketIdentityDomain.grant(any())).thenReturn(true);
        AppMarketAccountBriefDTO brief = new AppMarketAccountBriefDTO();
        brief.setNickname(NICKNAME);
        brief.setPhone(PHONE);
        when(appMarketAccountApi.accountBrief(anyLong(), any())).thenReturn(brief);
        when(appMarketAccountApi.registerChannel(any())).thenReturn(true);
        when(appMarketStoreApi.openStore(anyLong(), anyString())).thenReturn(true);
    }

    @Test
    @DisplayName("未配置权益不发放")
    void issue_noRightConfig_skips() {
        AppMarketAppDetailConfig config = config(List.of(AppMarketEnum.RewardType.COMMISSION), null);
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(config));

        assertFalse(appMarketRightsGrantDomain.issue(appOrder()));

        verifyNoInteractions(appMarketIdentityDomain, appMarketAccountApi, appMarketStoreApi);
    }

    @Test
    @DisplayName("历史订单无作用域快照: 按应用配置解析权益作用域")
    void issue_noSnapshot_fallbackConfigScope_grants() {
        AppMarketAppDetailConfig config = new AppMarketAppDetailConfig();
        config.setSettlementTime(AppMarketEnum.SettlementTime.RECEIVED);
        AppMarketRewardScopeConfig scope = new AppMarketRewardScopeConfig();
        scope.setScopeType(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL);
        scope.setRewardTypes(List.of(AppMarketEnum.RewardType.RIGHT));
        AppMarketRightsConfig rights = new AppMarketRightsConfig();
        rights.setRightType(AppMarketEnum.RightsType.PARTNER_IDENTITY);
        scope.setRights(List.of(rights));
        config.setRewardScopes(List.of(scope));
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(config));
        when(appMarketIdentityDomain.has(ACCOUNT_ID, AppMarketEnum.RightsType.PARTNER_IDENTITY)).thenReturn(false);

        assertTrue(appMarketRightsGrantDomain.issue(appOrder()));

        verify(appMarketIdentityDomain).grant(any());
    }

    @Test
    @DisplayName("权益按应用订单作用域快照归属: 快照优先于配置")
    void issue_snapshotScope_precedesConfig() {
        AppMarketAppDetailConfig config = new AppMarketAppDetailConfig();
        config.setSettlementTime(AppMarketEnum.SettlementTime.RECEIVED);
        AppMarketRewardScopeConfig goods = new AppMarketRewardScopeConfig();
        goods.setScopeType(AppMarketEnum.RewardScopeType.GOODS);
        goods.setRewardTypes(List.of(AppMarketEnum.RewardType.RIGHT));
        AppMarketRightsConfig partnerRight = new AppMarketRightsConfig();
        partnerRight.setRightType(AppMarketEnum.RightsType.PARTNER_IDENTITY);
        goods.setRights(List.of(partnerRight));
        AppMarketRewardScopeConfig normal = new AppMarketRewardScopeConfig();
        normal.setScopeType(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL);
        normal.setRewardTypes(List.of(AppMarketEnum.RewardType.RIGHT));
        AppMarketRightsConfig storeRight = new AppMarketRightsConfig();
        storeRight.setRightType(AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION);
        normal.setRights(List.of(storeRight));
        config.setRewardScopes(List.of(goods, normal));
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(config));
        when(appMarketStoreApi.storeExists(ACCOUNT_ID)).thenReturn(true);
        AppMarketAppOrderDTO order = appOrder();
        order.setScopeSnapshot(normal);

        assertTrue(appMarketRightsGrantDomain.issue(order));

        verify(appMarketStoreApi).storeExists(ACCOUNT_ID);
        verify(appMarketIdentityDomain, never()).has(ACCOUNT_ID, AppMarketEnum.RightsType.PARTNER_IDENTITY);
    }

    @Test
    @DisplayName("权益按应用订单奖励配置快照: 当前配置缺失仍按快照发放")
    void issue_scopeSnapshot_precedesCurrentConfig() {
        AppMarketAppDetailConfig config = new AppMarketAppDetailConfig();
        config.setSettlementTime(AppMarketEnum.SettlementTime.RECEIVED);
        AppMarketRewardScopeConfig normal = new AppMarketRewardScopeConfig();
        normal.setScopeType(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL);
        normal.setRewardTypes(List.of(AppMarketEnum.RewardType.COMMISSION));
        config.setRewardScopes(List.of(normal));
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(config));
        when(appMarketIdentityDomain.has(ACCOUNT_ID, AppMarketEnum.RightsType.PARTNER_IDENTITY)).thenReturn(false);
        AppMarketAppOrderDTO order = appOrder();
        AppMarketRewardScopeConfig snapshot = new AppMarketRewardScopeConfig();
        snapshot.setScopeType(AppMarketEnum.RewardScopeType.GOODS);
        snapshot.setRewardTypes(List.of(AppMarketEnum.RewardType.RIGHT));
        AppMarketRightsConfig right = new AppMarketRightsConfig();
        right.setRightType(AppMarketEnum.RightsType.PARTNER_IDENTITY);
        snapshot.setRights(List.of(right));
        order.setScopeSnapshot(snapshot);

        assertTrue(appMarketRightsGrantDomain.issue(order));

        verify(appMarketIdentityDomain).grant(any());
    }

    @Test
    @DisplayName("快照作用域未配置权益: 不发放在当前配置中的权益")
    void issue_snapshotWithoutRight_skips() {
        AppMarketAppDetailConfig config = new AppMarketAppDetailConfig();
        config.setSettlementTime(AppMarketEnum.SettlementTime.RECEIVED);
        AppMarketRewardScopeConfig normal = new AppMarketRewardScopeConfig();
        normal.setScopeType(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL);
        normal.setRewardTypes(List.of(AppMarketEnum.RewardType.RIGHT));
        AppMarketRightsConfig rights = new AppMarketRightsConfig();
        rights.setRightType(AppMarketEnum.RightsType.PARTNER_IDENTITY);
        normal.setRights(List.of(rights));
        config.setRewardScopes(List.of(normal));
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(config));
        AppMarketAppOrderDTO order = appOrder();
        AppMarketRewardScopeConfig snapshot = new AppMarketRewardScopeConfig();
        snapshot.setScopeType(AppMarketEnum.RewardScopeType.GOODS);
        snapshot.setRewardTypes(List.of(AppMarketEnum.RewardType.COMMISSION));
        order.setScopeSnapshot(snapshot);

        assertFalse(appMarketRightsGrantDomain.issue(order));

        verifyNoInteractions(appMarketIdentityDomain);
    }

    @Test
    @DisplayName("历史订单无作用域快照: 双作用域按配置解析指定商品优先")
    void issue_noSnapshot_fallbackGoodsPriority() {
        AppMarketAppDetailConfig config = new AppMarketAppDetailConfig();
        config.setSettlementTime(AppMarketEnum.SettlementTime.RECEIVED);
        AppMarketRewardScopeConfig normal = new AppMarketRewardScopeConfig();
        normal.setScopeType(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL);
        normal.setRewardTypes(List.of(AppMarketEnum.RewardType.RIGHT));
        AppMarketRightsConfig storeRight = new AppMarketRightsConfig();
        storeRight.setRightType(AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION);
        normal.setRights(List.of(storeRight));
        AppMarketRewardScopeConfig goods = new AppMarketRewardScopeConfig();
        goods.setScopeType(AppMarketEnum.RewardScopeType.GOODS);
        goods.setRewardTypes(List.of(AppMarketEnum.RewardType.RIGHT));
        AppMarketRightsConfig partnerRight = new AppMarketRightsConfig();
        partnerRight.setRightType(AppMarketEnum.RightsType.PARTNER_IDENTITY);
        goods.setRights(List.of(partnerRight));
        config.setRewardScopes(List.of(normal, goods));
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(config));
        when(appMarketIdentityDomain.has(ACCOUNT_ID, AppMarketEnum.RightsType.PARTNER_IDENTITY)).thenReturn(false);

        assertTrue(appMarketRightsGrantDomain.issue(appOrder()));

        verify(appMarketIdentityDomain).grant(any());
        verify(appMarketStoreApi, never()).storeExists(anyLong());
    }

    @Test
    @DisplayName("模板应用配置权益也不发放")
    void issue_templateApp_skips() {
        AppMarketAppDetailConfig config = config(List.of(AppMarketEnum.RewardType.RIGHT),
                AppMarketEnum.RightsType.PARTNER_IDENTITY);
        when(appMarketAppRepository.get(APP_ID))
                .thenReturn(app(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, config));

        assertFalse(appMarketRightsGrantDomain.issue(appOrder()));

        verifyNoInteractions(appMarketIdentityDomain, appMarketAccountApi, appMarketStoreApi);
    }

    @Test
    @DisplayName("首次发放合伙人身份写台账")
    void issue_partnerFirstTime_grants() {
        AppMarketAppDetailConfig config = config(List.of(AppMarketEnum.RewardType.COMMISSION,
                AppMarketEnum.RewardType.RIGHT), AppMarketEnum.RightsType.PARTNER_IDENTITY);
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(config));
        when(appMarketIdentityDomain.has(ACCOUNT_ID, AppMarketEnum.RightsType.PARTNER_IDENTITY)).thenReturn(false);

        assertTrue(appMarketRightsGrantDomain.issue(appOrder()));

        verify(appMarketIdentityDomain).grant(any());
        verifyNoInteractions(appMarketAccountApi, appMarketStoreApi);
    }

    @Test
    @DisplayName("已持有合伙人身份重购跳过")
    void issue_partnerHeld_skips() {
        AppMarketAppDetailConfig config = config(List.of(AppMarketEnum.RewardType.RIGHT),
                AppMarketEnum.RightsType.PARTNER_IDENTITY);
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(config));
        when(appMarketIdentityDomain.has(ACCOUNT_ID, AppMarketEnum.RightsType.PARTNER_IDENTITY)).thenReturn(true);

        assertFalse(appMarketRightsGrantDomain.issue(appOrder()));

        verify(appMarketIdentityDomain, never()).grant(any());
    }

    @Test
    @DisplayName("多选权益逐项发放")
    void issue_multipleRights_grantsEach() {
        AppMarketAppDetailConfig config = config(List.of(AppMarketEnum.RewardType.RIGHT),
                AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION, AppMarketEnum.RightsType.PARTNER_IDENTITY);
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(config));
        when(appMarketStoreApi.storeExists(ACCOUNT_ID)).thenReturn(true);

        assertTrue(appMarketRightsGrantDomain.issue(appOrder()));

        verify(appMarketIdentityDomain).has(ACCOUNT_ID, AppMarketEnum.RightsType.PARTNER_IDENTITY);
        verify(appMarketIdentityDomain, times(2)).grant(any());
    }

    @Test
    @DisplayName("多选权益部分已持有只发新权益")
    void issue_multipleRightsPartlyHeld_grantsMissing() {
        AppMarketAppDetailConfig config = config(List.of(AppMarketEnum.RewardType.RIGHT),
                AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION, AppMarketEnum.RightsType.PARTNER_IDENTITY);
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(config));
        when(appMarketStoreApi.storeExists(ACCOUNT_ID)).thenReturn(true);
        when(appMarketIdentityDomain.has(ACCOUNT_ID, AppMarketEnum.RightsType.PARTNER_IDENTITY)).thenReturn(true);

        assertTrue(appMarketRightsGrantDomain.issue(appOrder()));

        verify(appMarketIdentityDomain, times(1)).grant(any());
    }

    @Test
    @DisplayName("数字门店已开通: 跳过开户只落台账")
    void issue_digitalStoreOpened_skipsOpen() {
        AppMarketAppDetailConfig config = config(List.of(AppMarketEnum.RewardType.RIGHT),
                AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION);
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(config));
        when(appMarketStoreApi.storeExists(ACCOUNT_ID)).thenReturn(true);

        assertTrue(appMarketRightsGrantDomain.issue(appOrder()));

        verify(appMarketAccountApi, never()).registerChannel(any());
        verify(appMarketStoreApi, never()).openStore(anyLong(), anyString());
        verify(appMarketIdentityDomain).grant(any());
    }

    @Test
    @DisplayName("会员无门店: 经渠道注册开户后落台账")
    void issue_memberNoStore_registersChannel() {
        AppMarketAppDetailConfig config = config(List.of(AppMarketEnum.RewardType.RIGHT),
                AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION);
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(config));
        when(appMarketStoreApi.storeExists(ACCOUNT_ID)).thenReturn(false);
        when(appMarketAccountApi.isChannel(ACCOUNT_ID)).thenReturn(false);

        assertTrue(appMarketRightsGrantDomain.issue(appOrder()));

        ArgumentCaptor<AppMarketChannelRegisterDTO> captor =
                ArgumentCaptor.forClass(AppMarketChannelRegisterDTO.class);
        verify(appMarketAccountApi).registerChannel(captor.capture());
        assertEquals(AccountEnum.Identity.MEMBER, captor.getValue().getIdentity());
        assertEquals(ACCOUNT_ID, captor.getValue().getAccountId());
        assertEquals(PHONE, captor.getValue().getContactPhone());
        verify(appMarketStoreApi, never()).openStore(anyLong(), anyString());
        verify(appMarketIdentityDomain).grant(any());
    }

    @Test
    @DisplayName("渠道商补开店: 落权限后显式开店铺")
    void issue_channelNoStore_opensStore() {
        AppMarketAppDetailConfig config = config(List.of(AppMarketEnum.RewardType.RIGHT),
                AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION);
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(config));
        when(appMarketStoreApi.storeExists(ACCOUNT_ID)).thenReturn(false);
        when(appMarketAccountApi.isChannel(ACCOUNT_ID)).thenReturn(true);

        assertTrue(appMarketRightsGrantDomain.issue(appOrder()));

        ArgumentCaptor<AppMarketChannelRegisterDTO> captor =
                ArgumentCaptor.forClass(AppMarketChannelRegisterDTO.class);
        verify(appMarketAccountApi).registerChannel(captor.capture());
        assertEquals(AccountEnum.Identity.CHANNEL, captor.getValue().getIdentity());
        verify(appMarketStoreApi).openStore(ACCOUNT_ID, NICKNAME);
        verify(appMarketIdentityDomain).grant(any());
    }

    @Test
    @DisplayName("账号缺少手机号: 永久性失败跳过发放, 不抛异常不重试")
    void issue_accountPhoneMissing_skipsWithoutRetry() {
        AppMarketAppDetailConfig config = config(List.of(AppMarketEnum.RewardType.RIGHT),
                AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION);
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(config));
        when(appMarketStoreApi.storeExists(ACCOUNT_ID)).thenReturn(false);
        when(appMarketAccountApi.isChannel(ACCOUNT_ID)).thenReturn(false);
        AppMarketAccountBriefDTO brief = new AppMarketAccountBriefDTO();
        brief.setNickname(NICKNAME);
        when(appMarketAccountApi.accountBrief(anyLong(), any())).thenReturn(brief);

        assertFalse(appMarketRightsGrantDomain.issue(appOrder()));

        verify(appMarketAccountApi, never()).registerChannel(any());
        verify(appMarketStoreApi, never()).openStore(anyLong(), anyString());
        verify(appMarketIdentityDomain, never()).grant(any());
    }

    @Test
    @DisplayName("开户失败不落台账并抛出待重试")
    void issue_registerFailed_throwsAndNoGrant() {
        AppMarketAppDetailConfig config = config(List.of(AppMarketEnum.RewardType.RIGHT),
                AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION);
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(config));
        when(appMarketStoreApi.storeExists(ACCOUNT_ID)).thenReturn(false);
        when(appMarketAccountApi.isChannel(ACCOUNT_ID)).thenReturn(false);
        when(appMarketAccountApi.registerChannel(any())).thenReturn(false);

        assertThrows(BusinessException.class, () -> appMarketRightsGrantDomain.issue(appOrder()));

        verify(appMarketIdentityDomain, never()).grant(any());
    }

    @Test
    @DisplayName("渠道商开店失败不落台账并抛出待重试")
    void issue_openStoreFailed_throwsAndNoGrant() {
        AppMarketAppDetailConfig config = config(List.of(AppMarketEnum.RewardType.RIGHT),
                AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION);
        when(appMarketAppRepository.get(APP_ID)).thenReturn(app(config));
        when(appMarketStoreApi.storeExists(ACCOUNT_ID)).thenReturn(false);
        when(appMarketAccountApi.isChannel(ACCOUNT_ID)).thenReturn(true);
        when(appMarketStoreApi.openStore(anyLong(), anyString())).thenReturn(false);

        assertThrows(BusinessException.class, () -> appMarketRightsGrantDomain.issue(appOrder()));

        verify(appMarketIdentityDomain, never()).grant(any());
    }

    private AppMarketAppDetailConfig config(List<AppMarketEnum.RewardType> rewardTypes,
                                            AppMarketEnum.RightsType... rightTypes) {
        AppMarketAppDetailConfig config = new AppMarketAppDetailConfig();
        config.setSettlementTime(AppMarketEnum.SettlementTime.RECEIVED);
        AppMarketRewardScopeConfig scope = new AppMarketRewardScopeConfig();
        scope.setScopeType(AppMarketEnum.RewardScopeType.GOODS);
        scope.setRewardTypes(rewardTypes);
        if (rightTypes != null && rightTypes.length > 0) {
            List<AppMarketRightsConfig> rights = new ArrayList<>();
            for (AppMarketEnum.RightsType rightType : rightTypes) {
                AppMarketRightsConfig right = new AppMarketRightsConfig();
                right.setRightType(rightType);
                rights.add(right);
            }
            scope.setRights(rights);
        }
        config.setRewardScopes(List.of(scope));
        return config;
    }

    private AppMarketAppDTO app(AppMarketAppDetailConfig config) {
        return app(AppMarketEnum.AppType.PARTNER_ORDER, config);
    }

    private AppMarketAppDTO app(AppMarketEnum.AppType appType, AppMarketAppDetailConfig config) {
        AppMarketAppDTO app = new AppMarketAppDTO();
        app.setId(APP_ID);
        app.setAppType(appType);
        app.setStatus(CommonEnum.YesOrNo.YES);
        app.setEffectiveTime(LocalDateTime.of(2026, 12, 1, 0, 0));
        app.setDetailConfig(config);
        return app;
    }

    private AppMarketAppOrderDTO appOrder() {
        AppMarketAppOrderDTO appOrder = new AppMarketAppOrderDTO();
        appOrder.setOrderId(ORDER_ID);
        appOrder.setAppId(APP_ID);
        appOrder.setAccountId(ACCOUNT_ID);
        appOrder.setAppType(AppMarketEnum.AppType.PARTNER_ORDER);
        appOrder.setSourceAppId(APP_ID);
        appOrder.setSourceAppType(AppMarketEnum.AppType.PARTNER_ORDER);
        return appOrder;
    }
}
