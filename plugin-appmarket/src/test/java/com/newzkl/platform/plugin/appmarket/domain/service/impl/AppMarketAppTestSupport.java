package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.FissionEnum;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDetailConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketBaseConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleRef;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardScopeConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRoleAward;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRoleReward;
import com.newzkl.platform.plugin.appmarket.model.dto.CciRewardInstallment;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 应用市场应用测试夹具
 *
 * @author noah
 */
final class AppMarketAppTestSupport {

    private AppMarketAppTestSupport() {
    }

    static AppMarketRoleReward roleReward(FissionEnum.Role role, String jindouRatio, String cciRatio) {
        AppMarketRoleReward roleReward = new AppMarketRoleReward();
        roleReward.setRole(role);
        roleReward.setJindouRatio(new BigDecimal(jindouRatio));
        roleReward.setCciRatio(new BigDecimal(cciRatio));
        return roleReward;
    }

    static List<AppMarketRoleReward> activityRoles() {
        List<AppMarketRoleReward> roles = new ArrayList<>();
        for (FissionEnum.Role role : FissionEnum.Role.values()) {
            roles.add(roleReward(role, "5", "10"));
        }
        return roles;
    }

    static List<AppMarketRoleReward> templateRoles() {
        return new ArrayList<>(List.of(
                roleReward(FissionEnum.Role.ORDER_USER, "5", "10"),
                roleReward(FissionEnum.Role.STORE_OWNER, "5", "10"),
                roleReward(FissionEnum.Role.STORE_OWNER_PARENT, "5", "10")));
    }

    static AppMarketRewardRuleRef ruleRef(Long templateId) {
        AppMarketRewardRuleRef ref = new AppMarketRewardRuleRef();
        ref.setTemplateId(templateId);
        return ref;
    }

    static AppMarketRewardScopeConfig activityScope(List<Long> goodsIds) {
        AppMarketRewardScopeConfig scope = new AppMarketRewardScopeConfig();
        scope.setScopeType(AppMarketEnum.RewardScopeType.GOODS);
        scope.setStoreGoodsIds(goodsIds);
        scope.setRewardRule(ruleRef(10L));
        scope.setRoleRewards(activityRoles());
        return scope;
    }

    static AppMarketRewardScopeConfig templateScope(AppMarketEnum.RewardScopeType scopeType, List<Long> goodsIds) {
        AppMarketRewardScopeConfig scope = new AppMarketRewardScopeConfig();
        scope.setScopeType(scopeType);
        scope.setStoreGoodsIds(goodsIds);
        scope.setRewardRule(ruleRef(10L));
        scope.setRoleRewards(templateRoles());
        return scope;
    }

    static AppMarketAppDetailConfig activityConfig() {
        AppMarketAppDetailConfig config = new AppMarketAppDetailConfig();
        config.setSettlementTime(AppMarketEnum.SettlementTime.RECEIVED);
        config.setRefundRestrictions(List.of());
        config.setRewardTypes(List.of(AppMarketEnum.RewardType.COMMISSION));
        config.setRewardScopes(List.of(activityScope(List.of(1L, 2L))));
        return config;
    }

    static AppMarketAppDetailConfig templateConfig() {
        AppMarketAppDetailConfig config = new AppMarketAppDetailConfig();
        config.setSettlementTime(AppMarketEnum.SettlementTime.SETTLED);
        config.setRefundRestrictions(List.of());
        config.setRewardTypes(List.of(AppMarketEnum.RewardType.COMMISSION));
        config.setRewardScopes(List.of(
                templateScope(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL, null)));
        return config;
    }

    static AppMarketRewardRuleTemplateDTO ruleTemplate(Long id, String... ratios) {
        List<CciRewardInstallment> installments = new ArrayList<>();
        String[] actualRatios = ratios.length == 0 ? new String[]{"100"} : ratios;
        for (int index = 0; index < actualRatios.length; index++) {
            CciRewardInstallment installment = new CciRewardInstallment();
            installment.setSeq(index + 1);
            installment.setDelayDays(0);
            installment.setRatio(new BigDecimal(actualRatios[index]));
            installments.add(installment);
        }
        AppMarketRewardRuleTemplateConfig config = new AppMarketRewardRuleTemplateConfig();
        config.setJindouRatio(new BigDecimal("100"));
        config.setCciRules(installments);
        AppMarketRewardRuleTemplateDTO template = new AppMarketRewardRuleTemplateDTO();
        template.setId(id);
        template.setName("规则模板" + id);
        template.setConfig(config);
        return template;
    }

    static AppMarketBaseConfig baseConfig() {
        List<AppMarketRoleAward> roleAwards = new ArrayList<>();
        for (FissionEnum.Role role : FissionEnum.Role.values()) {
            AppMarketRoleAward roleAward = new AppMarketRoleAward();
            roleAward.setRole(role);
            roleAward.setAwardName("奖项" + role.getCode());
            roleAwards.add(roleAward);
        }
        AppMarketBaseConfig baseConfig = new AppMarketBaseConfig();
        baseConfig.setRoleAwards(roleAwards);
        baseConfig.setMonthlyDividendRatio(new BigDecimal("5"));
        baseConfig.setDividendAwardName("月度分红");
        return baseConfig;
    }

    static AppMarketAppDTO app(Long id, AppMarketEnum.AppType appType, AppMarketAppDetailConfig config) {
        AppMarketAppDTO app = new AppMarketAppDTO();
        app.setId(id);
        app.setAppType(appType);
        app.setName("应用" + id);
        app.setStatus(CommonEnum.YesOrNo.YES);
        app.setEffectiveTime(LocalDateTime.of(2026, 12, 1, 0, 0));
        app.setDetailConfig(config);
        return app;
    }
}
