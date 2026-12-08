package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.market.FissionEnum;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppGoodsRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketRewardRuleTemplateRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketTypeConfigDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDetailConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppGoodsDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardScopeConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRightsConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRoleReward;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 店铺分佣模板应用测试
 *
 * @author noah
 */
@DisplayName("店铺分佣模板应用")
@ExtendWith(MockitoExtension.class)
class AppMarketStoreCommissionTemplateTest {

    private static final LocalDateTime EFFECTIVE_TIME = LocalDateTime.of(2026, 12, 1, 0, 0);

    @Mock
    private AppMarketAppRepository appMarketAppRepository;

    @Mock
    private AppMarketAppGoodsRepository appMarketAppGoodsRepository;

    @Mock
    private AppMarketTypeConfigDomain appMarketTypeConfigDomain;

    @Mock
    private AppMarketRewardRuleTemplateRepository appMarketRewardRuleTemplateRepository;

    @InjectMocks
    private AppMarketAppDomainImpl appMarketAppDomain;

    @BeforeEach
    void setUp() {
        lenient().when(appMarketRewardRuleTemplateRepository.get(10L))
                .thenReturn(AppMarketAppTestSupport.ruleTemplate(10L));
    }

    private AppMarketAppDTO saveTemplate(AppMarketAppDetailConfig config) {
        when(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE))
                .thenReturn(AppMarketAppTestSupport.baseConfig());
        when(appMarketAppRepository.save(any())).thenReturn(1L);
        appMarketAppDomain.create(3, "默认模板", null, null, EFFECTIVE_TIME, config);
        ArgumentCaptor<AppMarketAppDTO> captor = ArgumentCaptor.forClass(AppMarketAppDTO.class);
        verify(appMarketAppRepository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("普通商品区间可保存")
    void create_normalScope_saves() {
        AppMarketAppDTO saved = saveTemplate(AppMarketAppTestSupport.templateConfig());

        assertEquals(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, saved.getAppType());
        assertEquals(1, saved.getDetailConfig().getRewardScopes().size());
        AppMarketRewardScopeConfig scope = saved.getDetailConfig().getRewardScopes().get(0);
        assertEquals(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL, scope.getScopeType());
        assertEquals(List.of(AppMarketEnum.RewardType.COMMISSION), scope.getRewardTypes());
        assertEquals(3, scope.getRoleRewards().size());
        assertNull(scope.getRights());
        assertNull(scope.getStoreGoodsIds());
        assertNotNull(scope.getRewardRule().getSnapshot());
    }

    @Test
    @DisplayName("普通与授权可分别配置不同比例")
    void create_normalAndAuthorized_saves() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.templateConfig();
        AppMarketRewardScopeConfig authorized = AppMarketAppTestSupport.templateScope(
                AppMarketEnum.RewardScopeType.STORE_GOODS_AUTHORIZED, null);
        authorized.getRoleRewards().get(0).setJindouRatio(new BigDecimal("8"));
        config.setRewardScopes(List.of(config.getRewardScopes().get(0), authorized));

        AppMarketAppDTO saved = saveTemplate(config);

        assertEquals(2, saved.getDetailConfig().getRewardScopes().size());
        assertEquals(0, saved.getDetailConfig().getRewardScopes().get(0).getRoleRewards().get(0)
                .getJindouRatio().compareTo(new BigDecimal("5")));
        assertEquals(0, saved.getDetailConfig().getRewardScopes().get(1).getRoleRewards().get(0)
                .getJindouRatio().compareTo(new BigDecimal("8")));
    }

    @Test
    @DisplayName("三种区间同时配置可保存")
    void create_threeScopes_saves() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.templateConfig();
        config.setRewardScopes(List.of(
                AppMarketAppTestSupport.templateScope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL, null),
                AppMarketAppTestSupport.templateScope(AppMarketEnum.RewardScopeType.STORE_GOODS_AUTHORIZED, null),
                AppMarketAppTestSupport.templateScope(AppMarketEnum.RewardScopeType.GOODS,
                        List.of(5L, 6L))));

        AppMarketAppDTO saved = saveTemplate(config);

        assertEquals(3, saved.getDetailConfig().getRewardScopes().size());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<AppMarketAppGoodsDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(appMarketAppGoodsRepository).batchSave(captor.capture());
        List<AppMarketAppGoodsDTO> rows = captor.getValue();
        assertEquals(2, rows.size());
        assertEquals(List.of(5L, 6L), rows.stream().map(AppMarketAppGoodsDTO::getGoodsId).toList());
    }

    @Test
    @DisplayName("同一作用域类型重复拒绝")
    void create_duplicateScopeType_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.templateConfig();
        config.setRewardScopes(List.of(
                AppMarketAppTestSupport.templateScope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL, null),
                AppMarketAppTestSupport.templateScope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL, null)));

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(3, "默认模板", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("指定商品为空拒绝")
    void create_specifiedGoodsMissing_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.templateConfig();
        config.setRewardScopes(List.of(
                AppMarketAppTestSupport.templateScope(AppMarketEnum.RewardScopeType.GOODS, null)));

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(3, "默认模板", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("普通区间携带商品拒绝")
    void create_normalWithGoods_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.templateConfig();
        config.getRewardScopes().get(0).setStoreGoodsIds(List.of(1L));

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(3, "默认模板", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("指定商品与类型区间允许重叠")
    void create_overlapAllowed() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.templateConfig();
        config.setRewardScopes(List.of(
                AppMarketAppTestSupport.templateScope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL, null),
                AppMarketAppTestSupport.templateScope(AppMarketEnum.RewardScopeType.GOODS, List.of(1L))));

        AppMarketAppDTO saved = saveTemplate(config);

        assertEquals(2, saved.getDetailConfig().getRewardScopes().size());
    }

    @Test
    @DisplayName("模板角色由运营配置: 两个角色可保存")
    void create_twoRoles_saves() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.templateConfig();
        List<AppMarketRoleReward> roles = new ArrayList<>(config.getRewardScopes().get(0).getRoleRewards());
        roles.remove(0);
        config.getRewardScopes().get(0).setRoleRewards(roles);

        AppMarketAppDTO saved = saveTemplate(config);

        assertEquals(2, saved.getDetailConfig().getRewardScopes().get(0).getRoleRewards().size());
    }

    @Test
    @DisplayName("模板角色由运营配置: 非默认角色可保存")
    void create_nonDefaultRole_saves() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.templateConfig();
        List<AppMarketRoleReward> roles = new ArrayList<>(config.getRewardScopes().get(0).getRoleRewards());
        roles.set(2, AppMarketAppTestSupport.roleReward(FissionEnum.Role.DIRECT_PARENT, "5", "10"));
        config.getRewardScopes().get(0).setRoleRewards(roles);

        AppMarketAppDTO saved = saveTemplate(config);

        assertTrue(saved.getDetailConfig().getRewardScopes().get(0).getRoleRewards().stream()
                .anyMatch(role -> role.getRole() == FissionEnum.Role.DIRECT_PARENT));
    }

    @Test
    @DisplayName("模板角色重复拒绝")
    void create_duplicateRole_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.templateConfig();
        List<AppMarketRoleReward> roles = new ArrayList<>(config.getRewardScopes().get(0).getRoleRewards());
        roles.set(1, AppMarketAppTestSupport.roleReward(FissionEnum.Role.ORDER_USER, "5", "10"));
        config.getRewardScopes().get(0).setRoleRewards(roles);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(3, "默认模板", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("模板角色为空可保存")
    void create_emptyRoles_saves() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.templateConfig();
        config.getRewardScopes().get(0).setRoleRewards(List.of());

        AppMarketAppDTO saved = saveTemplate(config);

        assertTrue(saved.getDetailConfig().getRewardScopes().get(0).getRoleRewards().isEmpty());
    }

    @Test
    @DisplayName("模板可配置权益")
    void create_rights_saves() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.templateConfig();
        AppMarketRewardScopeConfig scope = config.getRewardScopes().get(0);
        scope.setRewardTypes(List.of(AppMarketEnum.RewardType.COMMISSION, AppMarketEnum.RewardType.RIGHT));
        AppMarketRightsConfig rights = new AppMarketRightsConfig();
        rights.setRightType(AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION);
        scope.setRights(List.of(rights));

        AppMarketAppDTO saved = saveTemplate(config);

        AppMarketRewardScopeConfig savedScope = saved.getDetailConfig().getRewardScopes().get(0);
        assertNotNull(savedScope.getRights());
        assertEquals(AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION,
                savedScope.getRights().get(0).getRightType());
    }

    @Test
    @DisplayName("仅权益作用域可保存")
    void create_rightOnlyScope_saves() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.templateConfig();
        AppMarketRewardScopeConfig scope = config.getRewardScopes().get(0);
        scope.setRewardTypes(List.of(AppMarketEnum.RewardType.RIGHT));
        AppMarketRightsConfig rights = new AppMarketRightsConfig();
        rights.setRightType(AppMarketEnum.RightsType.PARTNER_IDENTITY);
        scope.setRights(List.of(rights));
        scope.setRewardRule(null);
        scope.setRoleRewards(null);

        AppMarketAppDTO saved = saveTemplate(config);

        AppMarketRewardScopeConfig savedScope = saved.getDetailConfig().getRewardScopes().get(0);
        assertEquals(List.of(AppMarketEnum.RewardType.RIGHT), savedScope.getRewardTypes());
        assertNull(savedScope.getRewardRule());
        assertNull(savedScope.getRoleRewards());
        assertEquals(AppMarketEnum.RightsType.PARTNER_IDENTITY, savedScope.getRights().get(0).getRightType());
    }

    @Test
    @DisplayName("模板角色携带奖项名称拒绝")
    void create_awardName_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.templateConfig();
        config.getRewardScopes().get(0).getRoleRewards().get(0).putUnknownField("awardName", "自返奖励");

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(3, "默认模板", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("重复创建模板拒绝")
    void create_singleTemplate_rejected() {
        when(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE))
                .thenReturn(AppMarketAppTestSupport.baseConfig());
        when(appMarketAppRepository.existsByAppType(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE))
                .thenReturn(true);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(3, "默认模板", null, null,
                EFFECTIVE_TIME, AppMarketAppTestSupport.templateConfig()));
        verify(appMarketAppRepository, never()).save(any());
    }

    @Test
    @DisplayName("基础配置缺失时创建模板拒绝")
    void create_baseConfigMissing_rejected() {
        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(3, "默认模板", null, null,
                EFFECTIVE_TIME, AppMarketAppTestSupport.templateConfig()));
        verify(appMarketAppRepository, never()).save(any());
    }

    @Test
    @DisplayName("模板分佣规则缺失拒绝")
    void create_rewardRuleMissing_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.templateConfig();
        config.getRewardScopes().get(0).setRewardRule(null);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(3, "默认模板", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("模板分佣规则不存在拒绝")
    void create_templateNotFound_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.templateConfig();
        config.getRewardScopes().get(0).getRewardRule().setTemplateId(99L);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(3, "默认模板", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("奖励类型为空拒绝")
    void create_emptyRewardTypes_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.templateConfig();
        config.getRewardScopes().get(0).setRewardTypes(null);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(3, "默认模板", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("模板详情返回基础配置供角色奖项名称读取")
    void detail_returnsBaseConfig() {
        AppMarketAppDTO existing = AppMarketAppTestSupport.app(5L,
                AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, AppMarketAppTestSupport.templateConfig());
        when(appMarketAppRepository.get(5L)).thenReturn(existing);
        when(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE))
                .thenReturn(AppMarketAppTestSupport.baseConfig());
        when(appMarketAppGoodsRepository.listByAppId(5L)).thenReturn(List.of());

        AppMarketAppDTO result = appMarketAppDomain.detail(5L);

        assertNotNull(result.getBaseConfig());
        assertEquals(7, result.getBaseConfig().getRoleAwards().size());
        assertEquals(3, result.getDetailConfig().getRewardScopes().get(0).getRoleRewards().size());
    }
}
