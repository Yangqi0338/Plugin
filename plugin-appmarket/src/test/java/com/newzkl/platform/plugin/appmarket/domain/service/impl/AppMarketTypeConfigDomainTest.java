package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketTypeConfigRepository;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketBaseConfig;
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

    private AppMarketBaseConfig config(String ratio) {
        AppMarketBaseConfig config = new AppMarketBaseConfig();
        config.setMonthlyDividendRatio(new BigDecimal(ratio));
        return config;
    }

    @Test
    @DisplayName("保存比例 0: 首次保存走新增")
    void save_ratioZero_inserts() {
        when(appMarketTypeConfigRepository.getByAppType(AppMarketEnum.AppType.PARTNER_ORDER)).thenReturn(null);

        appMarketTypeConfigDomain.saveBaseConfig(1, config("0"));

        verify(appMarketTypeConfigRepository).save(argThat(dto ->
                dto.getAppType() == AppMarketEnum.AppType.PARTNER_ORDER
                        && dto.getBaseConfig().getMonthlyDividendRatio().compareTo(BigDecimal.ZERO) == 0));
        verify(appMarketTypeConfigRepository, never()).update(argThat(dto -> true));
    }

    @Test
    @DisplayName("保存比例 1: 已存在配置走更新")
    void save_ratioOne_updatesExisting() {
        AppMarketTypeConfigDTO existing = new AppMarketTypeConfigDTO();
        existing.setId(10L);
        existing.setAppType(AppMarketEnum.AppType.PARTNER_ORDER);
        existing.setBaseConfig(config("0.05"));
        when(appMarketTypeConfigRepository.getByAppType(AppMarketEnum.AppType.PARTNER_ORDER)).thenReturn(existing);

        appMarketTypeConfigDomain.saveBaseConfig(1, config("1"));

        verify(appMarketTypeConfigRepository).update(argThat(dto ->
                dto.getId().equals(10L)
                        && dto.getBaseConfig().getMonthlyDividendRatio().compareTo(BigDecimal.ONE) == 0));
        verify(appMarketTypeConfigRepository, never()).save(argThat(dto -> true));
    }

    @Test
    @DisplayName("比例小于 0 拒绝")
    void save_ratioBelowZero_rejected() {
        assertThrows(BusinessException.class, () -> appMarketTypeConfigDomain.saveBaseConfig(1, config("-0.01")));
        verifyNoInteractions(appMarketTypeConfigRepository);
    }

    @Test
    @DisplayName("比例大于 1 拒绝")
    void save_ratioAboveOne_rejected() {
        assertThrows(BusinessException.class, () -> appMarketTypeConfigDomain.saveBaseConfig(1, config("1.01")));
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
        assertThrows(BusinessException.class, () -> appMarketTypeConfigDomain.saveBaseConfig(99, config("0.1")));
        verifyNoInteractions(appMarketTypeConfigRepository);
    }

    @Test
    @DisplayName("类型列表返回两类及已配置基础配置")
    void typeList_returnsTwoTypesWithConfigs() {
        AppMarketTypeConfigDTO partner = new AppMarketTypeConfigDTO();
        partner.setAppType(AppMarketEnum.AppType.PARTNER_ORDER);
        partner.setBaseConfig(config("0.05"));
        when(appMarketTypeConfigRepository.getByAppType(AppMarketEnum.AppType.PARTNER_ORDER)).thenReturn(partner);
        when(appMarketTypeConfigRepository.getByAppType(AppMarketEnum.AppType.ONLINE_STORE_OWNER)).thenReturn(null);

        List<AppMarketTypeDTO> result = appMarketTypeConfigDomain.typeList();

        assertEquals(2, result.size());
        assertEquals(AppMarketEnum.AppType.PARTNER_ORDER, result.get(0).getAppType());
        assertTrue(result.get(0).getBaseConfig().getMonthlyDividendRatio().compareTo(new BigDecimal("0.05")) == 0);
        assertEquals(AppMarketEnum.AppType.ONLINE_STORE_OWNER, result.get(1).getAppType());
        assertNull(result.get(1).getBaseConfig());
    }

    @Test
    @DisplayName("类型未配置时查询基础配置返回空")
    void baseConfig_notConfigured_returnsNull() {
        when(appMarketTypeConfigRepository.getByAppType(AppMarketEnum.AppType.PARTNER_ORDER)).thenReturn(null);

        assertNull(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.PARTNER_ORDER));
    }
}
