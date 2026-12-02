package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketActivityGoodsRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketActivityRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketTypeConfigDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketActivityDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketBaseConfig;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketActivityQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 应用活动领域服务测试
 *
 * @author noah
 */
@DisplayName("应用活动管理")
@ExtendWith(MockitoExtension.class)
class AppMarketActivityDomainTest {

    @Mock
    private AppMarketActivityRepository appMarketActivityRepository;

    @Mock
    private AppMarketActivityGoodsRepository appMarketActivityGoodsRepository;

    @Mock
    private AppMarketTypeConfigDomain appMarketTypeConfigDomain;

    @InjectMocks
    private AppMarketActivityDomainImpl appMarketActivityDomain;

    private AppMarketActivityDTO activity(Long id, AppMarketEnum.AppType appType, String name, AppMarketEnum.Status status) {
        AppMarketActivityDTO activity = new AppMarketActivityDTO();
        activity.setId(id);
        activity.setAppType(appType);
        activity.setName(name);
        activity.setStatus(status);
        return activity;
    }

    @Test
    @DisplayName("创建活动: 状态为空默认启用")
    void create_defaultEnabled_inserts() {
        when(appMarketActivityRepository.save(any())).thenReturn(100L);

        Long id = appMarketActivityDomain.create(1, "合伙人活动A", null, null);

        assertEquals(100L, id);
        verify(appMarketActivityRepository).save(argThat(dto ->
                dto.getAppType() == AppMarketEnum.AppType.PARTNER_ORDER
                        && "合伙人活动A".equals(dto.getName())
                        && dto.getStatus() == AppMarketEnum.Status.ENABLED
                        && dto.getDetailConfig() == null));
    }

    @Test
    @DisplayName("同一类型可创建多个活动")
    void create_multiple_underSameType() {
        when(appMarketActivityRepository.save(any())).thenReturn(1L, 2L);

        appMarketActivityDomain.create(1, "活动A", null, null);
        appMarketActivityDomain.create(1, "活动B", null, null);

        verify(appMarketActivityRepository, times(2)).save(any());
    }

    @Test
    @DisplayName("未知应用类型拒绝")
    void create_unknownAppType_rejected() {
        assertThrows(BusinessException.class, () -> appMarketActivityDomain.create(99, "活动A", null, null));
        verifyNoInteractions(appMarketActivityRepository);
    }

    @Test
    @DisplayName("活动名称为空拒绝")
    void create_blankName_rejected() {
        assertThrows(BusinessException.class, () -> appMarketActivityDomain.create(1, " ", null, null));
        verifyNoInteractions(appMarketActivityRepository);
    }

    @Test
    @DisplayName("未知状态拒绝")
    void create_unknownStatus_rejected() {
        assertThrows(BusinessException.class, () -> appMarketActivityDomain.create(1, "活动A", 99, null));
        verifyNoInteractions(appMarketActivityRepository);
    }

    @Test
    @DisplayName("更新活动: 停用保留记录")
    void update_disable() {
        AppMarketActivityDTO existing = activity(5L, AppMarketEnum.AppType.PARTNER_ORDER, "旧名称",
                AppMarketEnum.Status.ENABLED);
        when(appMarketActivityRepository.get(5L)).thenReturn(existing);

        appMarketActivityDomain.update(5L, null, "新名称", 2, null);

        verify(appMarketActivityRepository).update(argThat(dto ->
                dto.getId().equals(5L)
                        && dto.getAppType() == AppMarketEnum.AppType.PARTNER_ORDER
                        && "新名称".equals(dto.getName())
                        && dto.getStatus() == AppMarketEnum.Status.DISABLED));
    }

    @Test
    @DisplayName("更新活动: 修改应用类型被拒")
    void update_appTypeChanged_rejected() {
        AppMarketActivityDTO existing = activity(5L, AppMarketEnum.AppType.PARTNER_ORDER, "旧名称",
                AppMarketEnum.Status.ENABLED);
        when(appMarketActivityRepository.get(5L)).thenReturn(existing);

        assertThrows(BusinessException.class,
                () -> appMarketActivityDomain.update(5L, 2, "新名称", 1, null));
        verify(appMarketActivityRepository, never()).update(any());
    }

    @Test
    @DisplayName("更新活动: 活动不存在拒绝")
    void update_notFound_rejected() {
        when(appMarketActivityRepository.get(5L)).thenReturn(null);

        assertThrows(BusinessException.class,
                () -> appMarketActivityDomain.update(5L, null, "新名称", 1, null));
        verify(appMarketActivityRepository, never()).update(any());
    }

    @Test
    @DisplayName("分页委托仓储")
    void page_delegatesToRepository() {
        AppMarketActivityQuery query = new AppMarketActivityQuery();
        Page<AppMarketActivityDTO> page = new Page<>();
        when(appMarketActivityRepository.page(query)).thenReturn(page);

        assertSame(page, appMarketActivityDomain.page(query));
    }

    @Test
    @DisplayName("详情: 组装类型基础配置")
    void detail_includesBaseConfig() {
        AppMarketActivityDTO existing = activity(5L, AppMarketEnum.AppType.PARTNER_ORDER, "活动A",
                AppMarketEnum.Status.ENABLED);
        when(appMarketActivityRepository.get(5L)).thenReturn(existing);
        AppMarketBaseConfig baseConfig = new AppMarketBaseConfig();
        baseConfig.setMonthlyDividendRatio(new BigDecimal("0.05"));
        when(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.PARTNER_ORDER)).thenReturn(baseConfig);

        AppMarketActivityDTO result = appMarketActivityDomain.detail(5L);

        assertSame(existing, result);
        assertSame(baseConfig, result.getBaseConfig());
        assertEquals("合伙人报单", result.getAppTypeName());
    }

    @Test
    @DisplayName("详情: 类型未配置基础配置返回空")
    void detail_typeConfigMissing_returnsNullBaseConfig() {
        AppMarketActivityDTO existing = activity(5L, AppMarketEnum.AppType.ONLINE_STORE_OWNER, "活动A",
                AppMarketEnum.Status.ENABLED);
        when(appMarketActivityRepository.get(5L)).thenReturn(existing);
        when(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.ONLINE_STORE_OWNER)).thenReturn(null);

        AppMarketActivityDTO result = appMarketActivityDomain.detail(5L);

        assertNull(result.getBaseConfig());
    }

    @Test
    @DisplayName("详情: 活动不存在拒绝")
    void detail_notFound_rejected() {
        when(appMarketActivityRepository.get(5L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> appMarketActivityDomain.detail(5L));
    }
}
