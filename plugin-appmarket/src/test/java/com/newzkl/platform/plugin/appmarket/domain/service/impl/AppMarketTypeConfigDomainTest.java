package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.market.FissionEnum;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketTypeConfigRepository;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketBaseConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRoleAward;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketTypeConfigDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketTypeDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 应用类型基础配置领域服务测试
 *
 * @author noah
 */
@DisplayName("应用类型基础配置")
@ExtendWith(MockitoExtension.class)
class AppMarketTypeConfigDomainTest {

    @Mock
    private AppMarketTypeConfigRepository appMarketTypeConfigRepository;

    @InjectMocks
    private AppMarketTypeConfigDomainImpl appMarketTypeConfigDomain;

    private AppMarketBaseConfig config(String ratio, String dividendAwardName) {
        AppMarketBaseConfig config = new AppMarketBaseConfig();
        config.setRoleAwards(roleAwards());
        config.setMonthlyDividendRatio(new BigDecimal(ratio));
        config.setDividendAwardName(dividendAwardName);
        config.setDividendCondition(AppMarketEnum.DividendCondition.PARTNER);
        return config;
    }

    private List<AppMarketRoleAward> roleAwards() {
        List<AppMarketRoleAward> awards = new ArrayList<>();
        for (FissionEnum.Role role : FissionEnum.Role.values()) {
            awards.add(roleAward(role, role.getDefaultDisplayName() + "奖励"));
        }
        return awards;
    }

    private AppMarketRoleAward roleAward(FissionEnum.Role role, String awardName) {
        AppMarketRoleAward item = new AppMarketRoleAward();
        item.setRole(role);
        item.setAwardName(awardName);
        return item;
    }

    @Test
    @DisplayName("保存比例 0 且奖励名称为空: 首次保存走新增")
    void save_ratioZeroWithEmptyDividendName_inserts() {
        when(appMarketTypeConfigRepository.getByAppType(AppMarketEnum.AppType.PARTNER_ORDER)).thenReturn(null);

        appMarketTypeConfigDomain.saveBaseConfig(1, config("0", null));

        verify(appMarketTypeConfigRepository).save(argThat(dto ->
                dto.getAppType() == AppMarketEnum.AppType.PARTNER_ORDER
                        && dto.getBaseConfig().getMonthlyDividendRatio().compareTo(BigDecimal.ZERO) == 0
                        && dto.getBaseConfig().getDividendAwardName() == null));
        verify(appMarketTypeConfigRepository, never()).update(argThat(dto -> true));
    }

    @Test
    @DisplayName("保存比例 100 且奖励名称非空: 已存在配置走更新")
    void save_ratioHundredWithDividendName_updatesExisting() {
        AppMarketTypeConfigDTO existing = new AppMarketTypeConfigDTO();
        existing.setId(10L);
        existing.setAppType(AppMarketEnum.AppType.PARTNER_ORDER);
        existing.setBaseConfig(config("5", "生态共建回馈激励"));
        when(appMarketTypeConfigRepository.getByAppType(AppMarketEnum.AppType.PARTNER_ORDER)).thenReturn(existing);

        appMarketTypeConfigDomain.saveBaseConfig(1, config("100", "生态共建回馈激励"));

        verify(appMarketTypeConfigRepository).update(argThat(dto ->
                dto.getId().equals(10L)
                        && dto.getBaseConfig().getMonthlyDividendRatio().compareTo(new BigDecimal("100")) == 0));
        verify(appMarketTypeConfigRepository, never()).save(argThat(dto -> true));
    }

    @Test
    @DisplayName("保存比例 0 且奖励名称非空: 奖励名称原样保存")
    void save_ratioZeroWithDividendName_keepsName() {
        when(appMarketTypeConfigRepository.getByAppType(AppMarketEnum.AppType.PARTNER_ORDER)).thenReturn(null);

        appMarketTypeConfigDomain.saveBaseConfig(1, config("0", "生态共建回馈激励"));

        verify(appMarketTypeConfigRepository).save(argThat(dto ->
                "生态共建回馈激励".equals(dto.getBaseConfig().getDividendAwardName())));
    }

    @Test
    @DisplayName("比例小于 0 拒绝")
    void save_ratioBelowZero_rejected() {
        assertThrows(BusinessException.class,
                () -> appMarketTypeConfigDomain.saveBaseConfig(1, config("-0.01", "生态共建回馈激励")));
        verifyNoInteractions(appMarketTypeConfigRepository);
    }

    @Test
    @DisplayName("比例大于 100 拒绝")
    void save_ratioAboveHundred_rejected() {
        assertThrows(BusinessException.class,
                () -> appMarketTypeConfigDomain.saveBaseConfig(1, config("101", "生态共建回馈激励")));
        verifyNoInteractions(appMarketTypeConfigRepository);
    }

    @Test
    @DisplayName("基础配置为空拒绝")
    void save_nullConfig_rejected() {
        assertThrows(BusinessException.class, () -> appMarketTypeConfigDomain.saveBaseConfig(1, null));
        verifyNoInteractions(appMarketTypeConfigRepository);
    }

    @Test
    @DisplayName("月度分红比例为空拒绝")
    void save_nullRatio_rejected() {
        assertThrows(BusinessException.class, () -> appMarketTypeConfigDomain.saveBaseConfig(1, new AppMarketBaseConfig()));
        verifyNoInteractions(appMarketTypeConfigRepository);
    }

    @Test
    @DisplayName("未知应用类型拒绝")
    void save_unknownType_rejected() {
        assertThrows(BusinessException.class,
                () -> appMarketTypeConfigDomain.saveBaseConfig(99, config("10", "生态共建回馈激励")));
        verifyNoInteractions(appMarketTypeConfigRepository);
    }

    @Test
    @DisplayName("角色奖项配置缺失拒绝")
    void save_roleAwardsMissing_rejected() {
        AppMarketBaseConfig config = config("5", "生态共建回馈激励");
        config.setRoleAwards(null);

        assertThrows(BusinessException.class, () -> appMarketTypeConfigDomain.saveBaseConfig(1, config));
        verifyNoInteractions(appMarketTypeConfigRepository);
    }

    @Test
    @DisplayName("角色奖项不足 7 项拒绝")
    void save_roleAwardsIncomplete_rejected() {
        AppMarketBaseConfig config = config("5", "生态共建回馈激励");
        List<AppMarketRoleAward> awards = config.getRoleAwards();
        awards.remove(awards.size() - 1);

        assertThrows(BusinessException.class, () -> appMarketTypeConfigDomain.saveBaseConfig(1, config));
        verifyNoInteractions(appMarketTypeConfigRepository);
    }

    @Test
    @DisplayName("角色奖项超过 7 项拒绝")
    void save_roleAwardsOverflow_rejected() {
        AppMarketBaseConfig config = config("5", "生态共建回馈激励");
        config.getRoleAwards().add(roleAward(FissionEnum.Role.ORDER_USER, "重复项"));

        assertThrows(BusinessException.class, () -> appMarketTypeConfigDomain.saveBaseConfig(1, config));
        verifyNoInteractions(appMarketTypeConfigRepository);
    }

    @Test
    @DisplayName("角色编码重复拒绝")
    void save_roleAwardsDuplicateRole_rejected() {
        AppMarketBaseConfig config = config("5", "生态共建回馈激励");
        List<AppMarketRoleAward> awards = config.getRoleAwards();
        awards.set(awards.size() - 1, roleAward(FissionEnum.Role.ORDER_USER, "重复奖励"));

        assertThrows(BusinessException.class, () -> appMarketTypeConfigDomain.saveBaseConfig(1, config));
        verifyNoInteractions(appMarketTypeConfigRepository);
    }

    @Test
    @DisplayName("角色编码为空拒绝")
    void save_roleAwardsNullRole_rejected() {
        AppMarketBaseConfig config = config("5", "生态共建回馈激励");
        List<AppMarketRoleAward> awards = config.getRoleAwards();
        awards.set(0, roleAward(null, "空角色奖励"));

        assertThrows(BusinessException.class, () -> appMarketTypeConfigDomain.saveBaseConfig(1, config));
        verifyNoInteractions(appMarketTypeConfigRepository);
    }

    @Test
    @DisplayName("奖项名称可空且不限长度")
    void save_awardNamesOptionalAndUnlimited() {
        AppMarketBaseConfig config = config("5", "生态共建回馈激励");
        String longName = "奖".repeat(200);
        List<AppMarketRoleAward> awards = config.getRoleAwards();
        awards.set(0, roleAward(FissionEnum.Role.ORDER_USER, null));
        awards.set(1, roleAward(FissionEnum.Role.DIRECT_PARENT, ""));
        awards.set(2, roleAward(FissionEnum.Role.INDIRECT_PARENT, longName));
        when(appMarketTypeConfigRepository.getByAppType(AppMarketEnum.AppType.PARTNER_ORDER)).thenReturn(null);

        appMarketTypeConfigDomain.saveBaseConfig(1, config);

        verify(appMarketTypeConfigRepository).save(argThat(dto -> {
            List<AppMarketRoleAward> saved = dto.getBaseConfig().getRoleAwards();
            return saved.get(0).getRole() == FissionEnum.Role.ORDER_USER && saved.get(0).getAwardName() == null
                    && saved.get(1).getRole() == FissionEnum.Role.DIRECT_PARENT && "".equals(saved.get(1).getAwardName())
                    && longName.equals(saved.get(2).getAwardName());
        }));
    }

    @Test
    @DisplayName("角色奖项乱序保存按角色编码升序归一")
    void save_roleAwardsOutOfOrder_normalizedToCodeOrder() {
        AppMarketBaseConfig config = config("5", "生态共建回馈激励");
        List<AppMarketRoleAward> reversed = new ArrayList<>();
        for (FissionEnum.Role role : FissionEnum.Role.values()) {
            reversed.add(roleAward(role, role.name()));
        }
        Collections.reverse(reversed);
        config.setRoleAwards(reversed);
        when(appMarketTypeConfigRepository.getByAppType(AppMarketEnum.AppType.PARTNER_ORDER)).thenReturn(null);

        appMarketTypeConfigDomain.saveBaseConfig(1, config);

        verify(appMarketTypeConfigRepository).save(argThat(dto -> {
            List<AppMarketRoleAward> saved = dto.getBaseConfig().getRoleAwards();
            FissionEnum.Role[] roles = FissionEnum.Role.values();
            if (saved.size() != roles.length) {
                return false;
            }
            for (int i = 0; i < roles.length; i++) {
                if (saved.get(i).getRole() != roles[i] || !roles[i].name().equals(saved.get(i).getAwardName())) {
                    return false;
                }
            }
            return true;
        }));
    }

    @Test
    @DisplayName("比例大于 0 且奖励名称缺失拒绝")
    void save_ratioPositiveWithoutDividendName_rejected() {
        assertThrows(BusinessException.class,
                () -> appMarketTypeConfigDomain.saveBaseConfig(1, config("5", null)));
        verifyNoInteractions(appMarketTypeConfigRepository);
    }

    @Test
    @DisplayName("比例大于 0 且奖励名称空白拒绝")
    void save_ratioPositiveWithBlankDividendName_rejected() {
        assertThrows(BusinessException.class,
                () -> appMarketTypeConfigDomain.saveBaseConfig(1, config("5", "   ")));
        verifyNoInteractions(appMarketTypeConfigRepository);
    }

    @Test
    @DisplayName("比例大于 0 且分红条件缺失拒绝")
    void save_ratioPositiveWithoutDividendCondition_rejected() {
        AppMarketBaseConfig config = config("5", "生态共建回馈激励");
        config.setDividendCondition(null);

        assertThrows(BusinessException.class, () -> appMarketTypeConfigDomain.saveBaseConfig(1, config));
        verifyNoInteractions(appMarketTypeConfigRepository);
    }

    @Test
    @DisplayName("比例等于 0 且分红条件为空允许保存")
    void save_ratioZeroWithoutDividendCondition_allowed() {
        when(appMarketTypeConfigRepository.getByAppType(AppMarketEnum.AppType.PARTNER_ORDER)).thenReturn(null);
        AppMarketBaseConfig config = config("0", null);
        config.setDividendCondition(null);

        appMarketTypeConfigDomain.saveBaseConfig(1, config);

        verify(appMarketTypeConfigRepository).save(argThat(dto -> dto.getBaseConfig().getDividendCondition() == null));
    }

    @Test
    @DisplayName("分红条件合法值原样保存")
    void save_dividendCondition_persistedAsSubmitted() {
        when(appMarketTypeConfigRepository.getByAppType(AppMarketEnum.AppType.PARTNER_ORDER)).thenReturn(null);
        AppMarketBaseConfig partner = config("5", "生态共建回馈激励");
        partner.setDividendCondition(AppMarketEnum.DividendCondition.STORE_OWNER);

        appMarketTypeConfigDomain.saveBaseConfig(1, partner);

        verify(appMarketTypeConfigRepository).save(argThat(dto ->
                dto.getBaseConfig().getDividendCondition() == AppMarketEnum.DividendCondition.STORE_OWNER));
    }

    @Test
    @DisplayName("类型列表返回三类及已配置基础配置")
    void typeList_returnsThreeTypesWithConfigs() {
        AppMarketTypeConfigDTO partner = new AppMarketTypeConfigDTO();
        partner.setAppType(AppMarketEnum.AppType.PARTNER_ORDER);
        partner.setBaseConfig(config("5", "生态共建回馈激励"));
        when(appMarketTypeConfigRepository.getByAppType(AppMarketEnum.AppType.PARTNER_ORDER)).thenReturn(partner);
        when(appMarketTypeConfigRepository.getByAppType(AppMarketEnum.AppType.ONLINE_STORE_OWNER)).thenReturn(null);
        when(appMarketTypeConfigRepository.getByAppType(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE)).thenReturn(null);

        List<AppMarketTypeDTO> result = appMarketTypeConfigDomain.typeList();

        assertEquals(3, result.size());
        assertEquals(AppMarketEnum.AppType.PARTNER_ORDER, result.get(0).getAppType());
        assertTrue(result.get(0).getBaseConfig().getMonthlyDividendRatio().compareTo(new BigDecimal("5")) == 0);
        assertEquals(AppMarketEnum.AppType.ONLINE_STORE_OWNER, result.get(1).getAppType());
        assertNull(result.get(1).getBaseConfig());
        assertEquals(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, result.get(2).getAppType());
        assertNull(result.get(2).getBaseConfig());
    }

    @Test
    @DisplayName("类型未配置时查询基础配置返回空")
    void baseConfig_notConfigured_returnsNull() {
        when(appMarketTypeConfigRepository.getByAppType(AppMarketEnum.AppType.PARTNER_ORDER)).thenReturn(null);

        assertNull(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.PARTNER_ORDER));
    }

    @Test
    @DisplayName("按编码查询已配置类型的基础配置")
    void baseConfig_byCode_returnsConfigured() {
        AppMarketBaseConfig expected = config("5", "生态共建回馈激励");
        AppMarketTypeConfigDTO stored = new AppMarketTypeConfigDTO();
        stored.setAppType(AppMarketEnum.AppType.PARTNER_ORDER);
        stored.setBaseConfig(expected);
        when(appMarketTypeConfigRepository.getByAppType(AppMarketEnum.AppType.PARTNER_ORDER)).thenReturn(stored);

        assertEquals(expected, appMarketTypeConfigDomain.baseConfig(1));
    }

    @Test
    @DisplayName("按编码查询未配置类型返回空")
    void baseConfig_byCodeUnconfigured_returnsNull() {
        when(appMarketTypeConfigRepository.getByAppType(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE)).thenReturn(null);

        assertNull(appMarketTypeConfigDomain.baseConfig(3));
    }

    @Test
    @DisplayName("按编码查询未知类型拒绝")
    void baseConfig_byCodeUnknownType_rejected() {
        assertThrows(BusinessException.class, () -> appMarketTypeConfigDomain.baseConfig(99));
        verifyNoInteractions(appMarketTypeConfigRepository);
    }
}
