package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.newzkl.platform.base.common.core.model.enums.EnumDeserializerModifier;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.market.FissionEnum;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketStoreApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppGoodsRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketRewardRuleTemplateRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketTypeConfigDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDetailConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleRef;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardScopeConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRightsConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRoleReward;
import com.newzkl.platform.plugin.appmarket.model.dto.CciRewardInstallment;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 活动应用奖励配置校验测试
 *
 * @author noah
 */
@DisplayName("活动应用奖励配置")
@ExtendWith(MockitoExtension.class)
class AppMarketAppConfigValidationTest {

    private static final LocalDateTime EFFECTIVE_TIME = LocalDateTime.of(2026, 12, 1, 0, 0);

    @Mock
    private AppMarketAppRepository appMarketAppRepository;

    @Mock
    private AppMarketAppGoodsRepository appMarketAppGoodsRepository;

    @Mock
    private AppMarketTypeConfigDomain appMarketTypeConfigDomain;

    @Mock
    private AppMarketRewardRuleTemplateRepository appMarketRewardRuleTemplateRepository;

    @Mock
    private AppMarketStoreApi appMarketStoreApi;

    @InjectMocks
    private AppMarketAppDomainImpl appMarketAppDomain;

    @BeforeEach
    void setUp() {
        lenient().when(appMarketRewardRuleTemplateRepository.get(10L))
                .thenReturn(AppMarketAppTestSupport.ruleTemplate(10L));
        lenient().when(appMarketTypeConfigDomain.baseConfig(any(AppMarketEnum.AppType.class)))
                .thenReturn(AppMarketAppTestSupport.baseConfig());
        lenient().when(appMarketStoreApi.existingStoreIds(anyList()))
                .thenAnswer(invocation -> new LinkedHashSet<>(invocation.<List<Long>>getArgument(0)));
    }

    private AppMarketAppDTO save(AppMarketAppDetailConfig config) {
        when(appMarketAppRepository.save(any())).thenReturn(1L);
        appMarketAppDomain.create(1, "活动A", null, null, EFFECTIVE_TIME, config);
        ArgumentCaptor<AppMarketAppDTO> captor = ArgumentCaptor.forClass(AppMarketAppDTO.class);
        verify(appMarketAppRepository).save(captor.capture());
        return captor.getValue();
    }

    private AppMarketRightsConfig rights(AppMarketEnum.RightsType rightType) {
        AppMarketRightsConfig rights = new AppMarketRightsConfig();
        rights.setRightType(rightType);
        return rights;
    }

    @Test
    @DisplayName("分佣配置可保存并生成快照")
    void create_commission_saves() {
        AppMarketAppDTO saved = save(AppMarketAppTestSupport.activityConfig());

        assertEquals(1, saved.getDetailConfig().getRewardScopes().size());
        AppMarketRewardScopeConfig scope = saved.getDetailConfig().getRewardScopes().get(0);
        assertEquals(AppMarketEnum.RewardScopeType.GOODS, scope.getScopeType());
        assertEquals(List.of(AppMarketEnum.RewardType.COMMISSION), scope.getRewardTypes());
        assertEquals(FissionEnum.Role.values().length, scope.getRoleRewards().size());
        assertNull(scope.getRights());
        assertNotNull(scope.getRewardRule().getSnapshot());
        assertEquals(0, scope.getRewardRule().getSnapshot().getJindouRatio().compareTo(new BigDecimal("100")));
    }

    @Test
    @DisplayName("仅权益可保存")
    void create_rightOnly_saves() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        AppMarketRewardScopeConfig scope = config.getRewardScopes().get(0);
        scope.setRewardTypes(List.of(AppMarketEnum.RewardType.RIGHT));
        scope.setRights(List.of(rights(AppMarketEnum.RightsType.PARTNER_IDENTITY)));
        scope.setRewardRule(null);
        scope.setRoleRewards(null);

        AppMarketAppDTO saved = save(config);

        AppMarketRewardScopeConfig savedScope = saved.getDetailConfig().getRewardScopes().get(0);
        assertNull(savedScope.getRewardRule());
        assertNull(savedScope.getRoleRewards());
        assertEquals(AppMarketEnum.RightsType.PARTNER_IDENTITY,
                savedScope.getRights().get(0).getRightType());
    }

    @Test
    @DisplayName("分佣与权益同时配置可保存")
    void create_commissionAndRight_saves() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        AppMarketRewardScopeConfig scope = config.getRewardScopes().get(0);
        scope.setRewardTypes(List.of(AppMarketEnum.RewardType.COMMISSION, AppMarketEnum.RewardType.RIGHT));
        scope.setRights(List.of(rights(AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION)));

        AppMarketAppDTO saved = save(config);

        AppMarketRewardScopeConfig savedScope = saved.getDetailConfig().getRewardScopes().get(0);
        assertEquals(2, savedScope.getRewardTypes().size());
        assertNotNull(savedScope.getRights());
        assertNotNull(savedScope.getRewardRule());
    }

    @Test
    @DisplayName("权益多选可保存")
    void create_multipleRights_saves() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        AppMarketRewardScopeConfig scope = config.getRewardScopes().get(0);
        scope.setRewardTypes(List.of(AppMarketEnum.RewardType.RIGHT));
        scope.setRights(List.of(
                rights(AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION),
                rights(AppMarketEnum.RightsType.PARTNER_IDENTITY)));
        scope.setRewardRule(null);
        scope.setRoleRewards(null);

        AppMarketAppDTO saved = save(config);

        assertEquals(List.of(AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION,
                        AppMarketEnum.RightsType.PARTNER_IDENTITY),
                saved.getDetailConfig().getRewardScopes().get(0).getRights().stream()
                        .map(AppMarketRightsConfig::getRightType).toList());
    }

    @Test
    @DisplayName("奖励类型为空拒绝")
    void create_emptyRewardTypes_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.getRewardScopes().get(0).setRewardTypes(List.of());

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("作用域类型重复拒绝")
    void create_multipleScopes_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.setRewardScopes(List.of(
                AppMarketAppTestSupport.activityScope(List.of(1L)),
                AppMarketAppTestSupport.activityScope(List.of(2L))));

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("多个不同作用域可保存")
    void create_multipleDifferentScopes_saves() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.setRewardScopes(List.of(
                AppMarketAppTestSupport.activityScope(List.of(1L)),
                AppMarketAppTestSupport.templateScope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL, null)));

        AppMarketAppDTO saved = save(config);

        assertEquals(2, saved.getDetailConfig().getRewardScopes().size());
    }

    @Test
    @DisplayName("活动可配置门店商品作用域")
    void create_storeGoodsScope_saves() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.setRewardScopes(List.of(
                AppMarketAppTestSupport.templateScope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL, null)));

        AppMarketAppDTO saved = save(config);

        assertEquals(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL,
                saved.getDetailConfig().getRewardScopes().get(0).getScopeType());
        assertEquals("门店所有商品",
                saved.getDetailConfig().getRewardScopes().get(0).getScopeType().getValue());
    }

    @Test
    @DisplayName("已删除的授权区间编码视为未知作用域类型拒绝")
    void create_removedAuthorizedScopeCode_rejected() throws Exception {
        SimpleModule module = new SimpleModule("enumDeserializeModule");
        module.setDeserializerModifier(new EnumDeserializerModifier());
        ObjectMapper mapper = new ObjectMapper().registerModule(module);
        AppMarketRewardScopeConfig scope = mapper.readValue(
                "{\"scopeType\":3}", AppMarketRewardScopeConfig.class);
        assertNull(scope.getScopeType());

        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.setRewardScopes(List.of(scope));

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("活动商品为空拒绝")
    void create_activityGoodsMissing_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.getRewardScopes().get(0).setStoreGoodsIds(null);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("角色奖励为空可保存")
    void create_roleRewardsMissing_saves() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.getRewardScopes().get(0).setRoleRewards(null);

        AppMarketAppDTO saved = save(config);

        assertNull(saved.getDetailConfig().getRewardScopes().get(0).getRoleRewards());
    }

    @Test
    @DisplayName("奖励作用域为空拒绝")
    void create_scopesEmpty_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.setRewardScopes(List.of());

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("多个作用域各自奖励类型可保存")
    void create_multipleScopesWithOwnRewardTypes_saves() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        AppMarketRewardScopeConfig rightsScope = AppMarketAppTestSupport.templateScope(
                AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL, null);
        rightsScope.setRewardTypes(List.of(AppMarketEnum.RewardType.RIGHT));
        rightsScope.setRights(List.of(rights(AppMarketEnum.RightsType.PARTNER_IDENTITY)));
        rightsScope.setRewardRule(null);
        rightsScope.setRoleRewards(null);
        config.setRewardScopes(List.of(
                AppMarketAppTestSupport.activityScope(List.of(1L, 2L)), rightsScope));

        AppMarketAppDTO saved = save(config);

        assertEquals(List.of(AppMarketEnum.RewardType.COMMISSION),
                saved.getDetailConfig().getRewardScopes().get(0).getRewardTypes());
        assertEquals(List.of(AppMarketEnum.RewardType.RIGHT),
                saved.getDetailConfig().getRewardScopes().get(1).getRewardTypes());
        assertNotNull(saved.getDetailConfig().getRewardScopes().get(1).getRights());
    }

    @Test
    @DisplayName("未启用分佣却配置分佣规则拒绝")
    void create_ruleWithoutCommission_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        AppMarketRewardScopeConfig scope = config.getRewardScopes().get(0);
        scope.setRewardTypes(List.of(AppMarketEnum.RewardType.RIGHT));
        scope.setRights(List.of(rights(AppMarketEnum.RightsType.PARTNER_IDENTITY)));

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("角色奖励重复拒绝")
    void create_roleRewardsDuplicate_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        List<AppMarketRoleReward> roles = new ArrayList<>(config.getRewardScopes().get(0).getRoleRewards());
        roles.set(1, AppMarketAppTestSupport.roleReward(FissionEnum.Role.ORDER_USER, "5", "10"));
        config.getRewardScopes().get(0).setRoleRewards(roles);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("角色奖励携带奖项名称拒绝")
    void create_roleAwardName_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.getRewardScopes().get(0).getRoleRewards().get(0).putUnknownField("awardName", "自返奖励");

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("奖励比例非法拒绝")
    void create_invalidRewardRatio_rejected() {
        AppMarketAppDetailConfig rateTooHigh = AppMarketAppTestSupport.activityConfig();
        rateTooHigh.getRewardScopes().get(0).getRoleRewards().get(0).setJindouRatio(new BigDecimal("150"));
        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, rateTooHigh));

        AppMarketAppDetailConfig cciNegative = AppMarketAppTestSupport.activityConfig();
        cciNegative.getRewardScopes().get(0).getRoleRewards().get(0).setCciRatio(new BigDecimal("-1"));
        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, cciNegative));

        AppMarketAppDetailConfig ratioMissing = AppMarketAppTestSupport.activityConfig();
        ratioMissing.getRewardScopes().get(0).getRoleRewards().get(0).setJindouRatio(null);
        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, ratioMissing));

        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("权益类型缺失拒绝")
    void create_rightsMissing_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        AppMarketRewardScopeConfig scope = config.getRewardScopes().get(0);
        scope.setRewardTypes(List.of(AppMarketEnum.RewardType.RIGHT));
        scope.setRewardRule(null);
        scope.setRoleRewards(null);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("未启用权益却配置权益拒绝")
    void create_rightsUnexpected_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.getRewardScopes().get(0).setRights(List.of(rights(AppMarketEnum.RightsType.PARTNER_IDENTITY)));

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("权益类型重复拒绝")
    void create_rightsDuplicate_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        AppMarketRewardScopeConfig scope = config.getRewardScopes().get(0);
        scope.setRewardTypes(List.of(AppMarketEnum.RewardType.RIGHT));
        scope.setRights(List.of(
                rights(AppMarketEnum.RightsType.PARTNER_IDENTITY),
                rights(AppMarketEnum.RightsType.PARTNER_IDENTITY)));
        scope.setRewardRule(null);
        scope.setRoleRewards(null);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("权益门槛字段拒绝")
    void create_rightsThreshold_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        AppMarketRewardScopeConfig scope = config.getRewardScopes().get(0);
        scope.setRewardTypes(List.of(AppMarketEnum.RewardType.RIGHT));
        scope.setRights(List.of(rights(AppMarketEnum.RightsType.PARTNER_IDENTITY)));
        scope.getRights().get(0).putUnknownField("thresholdAmount", 100);
        scope.setRewardRule(null);
        scope.setRoleRewards(null);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("分佣规则缺失拒绝")
    void create_rewardRuleMissing_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.getRewardScopes().get(0).setRewardRule(null);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("分佣规则模板ID为空拒绝")
    void create_templateIdNull_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.getRewardScopes().get(0).getRewardRule().setTemplateId(null);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("分佣规则模板不存在拒绝")
    void create_templateNotFound_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.getRewardScopes().get(0).getRewardRule().setTemplateId(99L);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("保存时用平台模板覆盖客户端快照")
    void create_snapshotOverwritten() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        AppMarketRewardRuleRef ruleRef = config.getRewardScopes().get(0).getRewardRule();
        AppMarketRewardRuleTemplateConfig fakeSnapshot = new AppMarketRewardRuleTemplateConfig();
        fakeSnapshot.setJindouRatio(new BigDecimal("1"));
        fakeSnapshot.setCciRules(List.of());
        ruleRef.setSnapshot(fakeSnapshot);

        AppMarketAppDTO saved = save(config);

        AppMarketRewardRuleTemplateConfig snapshot = saved.getDetailConfig().getRewardScopes().get(0)
                .getRewardRule().getSnapshot();
        assertEquals(0, snapshot.getJindouRatio().compareTo(new BigDecimal("100")));
        assertEquals(1, snapshot.getCciRules().size());
        assertEquals(0, snapshot.getCciRules().get(0).getRatio().compareTo(new BigDecimal("100")));
    }

    @Test
    @DisplayName("更新时重新生成快照")
    void update_resnapshot() {
        AppMarketAppDTO existing = AppMarketAppTestSupport.app(5L, AppMarketEnum.AppType.PARTNER_ORDER,
                AppMarketAppTestSupport.activityConfig());
        when(appMarketAppRepository.get(5L)).thenReturn(existing);
        when(appMarketRewardRuleTemplateRepository.get(10L))
                .thenReturn(AppMarketAppTestSupport.ruleTemplate(10L, "60", "40"));

        appMarketAppDomain.update(5L, null, "活动A", null, null, EFFECTIVE_TIME,
                AppMarketAppTestSupport.activityConfig());

        ArgumentCaptor<AppMarketAppDTO> captor = ArgumentCaptor.forClass(AppMarketAppDTO.class);
        verify(appMarketAppRepository).update(captor.capture());
        AppMarketRewardRuleTemplateConfig snapshot = captor.getValue().getDetailConfig()
                .getRewardScopes().get(0).getRewardRule().getSnapshot();
        assertEquals(2, snapshot.getCciRules().size());
        assertEquals(0, snapshot.getCciRules().get(0).getRatio().compareTo(new BigDecimal("60")));
    }

    @Test
    @DisplayName("门店范围不传: 归一为全部范围")
    void create_storeScopeMissing_normalizedToAll() {
        AppMarketAppDTO saved = save(AppMarketAppTestSupport.activityConfig());

        assertEquals(AppMarketEnum.StoreScopeType.ALL, saved.getDetailConfig().getStoreScopeType());
        assertNotNull(saved.getDetailConfig().getStoreIds());
        assertTrue(saved.getDetailConfig().getStoreIds().isEmpty());
        verifyNoInteractions(appMarketStoreApi);
    }

    @Test
    @DisplayName("指定门店: 去重保序保存")
    void create_storeScopeSpecified_deduped() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.setStoreScopeType(AppMarketEnum.StoreScopeType.SPECIFIED);
        config.setStoreIds(new ArrayList<>(List.of(3L, 1L, 3L)));

        AppMarketAppDTO saved = save(config);

        assertEquals(List.of(3L, 1L), saved.getDetailConfig().getStoreIds());
    }

    @Test
    @DisplayName("指定门店列表为空或缺失: 拒绝")
    void create_storeScopeSpecifiedEmpty_rejected() {
        AppMarketAppDetailConfig empty = AppMarketAppTestSupport.activityConfig();
        empty.setStoreScopeType(AppMarketEnum.StoreScopeType.SPECIFIED);
        empty.setStoreIds(new ArrayList<>());
        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, empty));

        AppMarketAppDetailConfig missing = AppMarketAppTestSupport.activityConfig();
        missing.setStoreScopeType(AppMarketEnum.StoreScopeType.SPECIFIED);
        missing.setStoreIds(null);
        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, missing));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("门店不存在: 拒绝并列出门店ID")
    void create_storeScopeStoreMissing_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.setStoreScopeType(AppMarketEnum.StoreScopeType.SPECIFIED);
        config.setStoreIds(List.of(1L, 9L));
        when(appMarketStoreApi.existingStoreIds(anyList())).thenReturn(Set.of(1L));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> appMarketAppDomain.create(1, "活动A", null, null, EFFECTIVE_TIME, config));
        assertTrue(exception.getMessage().contains("9"));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("全部范围携带门店: 拒绝")
    void create_storeScopeAllWithStoreIds_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.setStoreScopeType(AppMarketEnum.StoreScopeType.ALL);
        config.setStoreIds(List.of(1L));

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("线下门店本期: 拒绝")
    void create_storeScopeOffline_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.setStoreScopeType(AppMarketEnum.StoreScopeType.OFFLINE);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "活动A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("指定门店切回全部范围: 门店列表写为空列表")
    void update_storeScopeToAll_clearsStoreIds() {
        AppMarketAppDetailConfig existingConfig = AppMarketAppTestSupport.activityConfig();
        existingConfig.setStoreScopeType(AppMarketEnum.StoreScopeType.SPECIFIED);
        existingConfig.setStoreIds(new ArrayList<>(List.of(3L)));
        when(appMarketAppRepository.get(5L)).thenReturn(
                AppMarketAppTestSupport.app(5L, AppMarketEnum.AppType.PARTNER_ORDER, existingConfig));

        appMarketAppDomain.update(5L, null, "活动A", null, null, EFFECTIVE_TIME,
                AppMarketAppTestSupport.activityConfig());

        ArgumentCaptor<AppMarketAppDTO> captor = ArgumentCaptor.forClass(AppMarketAppDTO.class);
        verify(appMarketAppRepository).update(captor.capture());
        AppMarketAppDetailConfig savedConfig = captor.getValue().getDetailConfig();
        assertEquals(AppMarketEnum.StoreScopeType.ALL, savedConfig.getStoreScopeType());
        assertNotNull(savedConfig.getStoreIds());
        assertTrue(savedConfig.getStoreIds().isEmpty());
    }
}
