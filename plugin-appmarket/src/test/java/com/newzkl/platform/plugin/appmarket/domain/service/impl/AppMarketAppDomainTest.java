package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketStoreApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppGoodsRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketRewardRuleTemplateRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketTypeConfigDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDetailConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppListDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketBaseConfig;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketAppQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 应用市场应用管理测试
 *
 * @author noah
 */
@DisplayName("应用市场应用管理")
@ExtendWith(MockitoExtension.class)
class AppMarketAppDomainTest {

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
    }

    @Test
    @DisplayName("创建应用: 默认启用并保存生效时间")
    void create_defaultEnabled() {
        when(appMarketAppRepository.save(any())).thenReturn(100L);

        Long id = appMarketAppDomain.create(1, "合伙人活动A", "合伙人活动说明", null, EFFECTIVE_TIME,
                AppMarketAppTestSupport.activityConfig());

        assertEquals(100L, id);
        ArgumentCaptor<AppMarketAppDTO> captor = ArgumentCaptor.forClass(AppMarketAppDTO.class);
        verify(appMarketAppRepository).save(captor.capture());
        AppMarketAppDTO saved = captor.getValue();
        assertEquals(AppMarketEnum.AppType.PARTNER_ORDER, saved.getAppType());
        assertEquals("合伙人活动A", saved.getName());
        assertEquals("合伙人活动说明", saved.getDescription());
        assertEquals(CommonEnum.YesOrNo.YES, saved.getStatus());
        assertEquals(EFFECTIVE_TIME, saved.getEffectiveTime());
    }

    @Test
    @DisplayName("同一类型可创建多个应用")
    void create_multipleUnderSameType() {
        when(appMarketAppRepository.save(any())).thenReturn(1L, 2L);

        appMarketAppDomain.create(1, "活动A", null, null, EFFECTIVE_TIME,
                AppMarketAppTestSupport.activityConfig());
        appMarketAppDomain.create(1, "活动B", null, null, EFFECTIVE_TIME,
                AppMarketAppTestSupport.activityConfig());

        verify(appMarketAppRepository, times(2)).save(any());
    }

    @Test
    @DisplayName("未知应用类型拒绝")
    void create_unknownAppType_rejected() {
        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(99, "应用A", null, null,
                EFFECTIVE_TIME, AppMarketAppTestSupport.activityConfig()));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("应用名称为空拒绝")
    void create_blankName_rejected() {
        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, " ", null, null,
                EFFECTIVE_TIME, AppMarketAppTestSupport.activityConfig()));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("未知状态拒绝")
    void create_unknownStatus_rejected() {
        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "应用A", null, 99,
                EFFECTIVE_TIME, AppMarketAppTestSupport.activityConfig()));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("生效时间缺失拒绝")
    void create_nullEffectiveTime_rejected() {
        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "应用A", null, null,
                null, AppMarketAppTestSupport.activityConfig()));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("详细配置缺失拒绝")
    void create_nullConfig_rejected() {
        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "应用A", null, null,
                EFFECTIVE_TIME, null));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("说明不限长度")
    void create_longDescription_saves() {
        when(appMarketAppRepository.save(any())).thenReturn(1L);
        String description = "x".repeat(121);

        appMarketAppDomain.create(1, "应用A", description, null, EFFECTIVE_TIME,
                AppMarketAppTestSupport.activityConfig());

        ArgumentCaptor<AppMarketAppDTO> captor = ArgumentCaptor.forClass(AppMarketAppDTO.class);
        verify(appMarketAppRepository).save(captor.capture());
        assertEquals(description, captor.getValue().getDescription());
    }

    @Test
    @DisplayName("结算时间为空拒绝")
    void create_nullSettlementTime_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.setSettlementTime(null);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "应用A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("退款限制重复拒绝")
    void create_duplicateRefundRestriction_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.setRefundRestrictions(List.of(AppMarketEnum.RefundRestriction.NO_CANCEL,
                AppMarketEnum.RefundRestriction.NO_CANCEL));

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "应用A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("退款限制超过 4 项拒绝")
    void create_tooManyRefundRestrictions_rejected() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.setRefundRestrictions(List.of(
                AppMarketEnum.RefundRestriction.NO_CANCEL,
                AppMarketEnum.RefundRestriction.NO_REFUND_ONLY,
                AppMarketEnum.RefundRestriction.NO_EXCHANGE,
                AppMarketEnum.RefundRestriction.NO_RETURN_REFUND,
                AppMarketEnum.RefundRestriction.NO_CANCEL));

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "应用A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("退款限制为空可保存")
    void create_emptyRefundRestrictions_saves() {
        when(appMarketAppRepository.save(any())).thenReturn(1L);
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.setRefundRestrictions(List.of());

        appMarketAppDomain.create(1, "应用A", null, null, EFFECTIVE_TIME, config);

        verify(appMarketAppRepository).save(any());
    }

    @Test
    @DisplayName("四项退款限制可保存")
    void create_allRefundRestrictions_saves() {
        when(appMarketAppRepository.save(any())).thenReturn(1L);
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.setRefundRestrictions(List.of(
                AppMarketEnum.RefundRestriction.NO_CANCEL,
                AppMarketEnum.RefundRestriction.NO_REFUND_ONLY,
                AppMarketEnum.RefundRestriction.NO_EXCHANGE,
                AppMarketEnum.RefundRestriction.NO_RETURN_REFUND));

        appMarketAppDomain.create(1, "应用A", null, null, EFFECTIVE_TIME, config);

        verify(appMarketAppRepository).save(any());
    }

    @Test
    @DisplayName("说明为空可保存")
    void create_nullDescription_saves() {
        when(appMarketAppRepository.save(any())).thenReturn(1L);

        appMarketAppDomain.create(1, "应用A", null, null, EFFECTIVE_TIME,
                AppMarketAppTestSupport.activityConfig());

        ArgumentCaptor<AppMarketAppDTO> captor = ArgumentCaptor.forClass(AppMarketAppDTO.class);
        verify(appMarketAppRepository).save(captor.capture());
        assertNull(captor.getValue().getDescription());
    }

    @Test
    @DisplayName("活动类型基础配置缺失时创建拒绝")
    void create_activityBaseConfigMissing_rejected() {
        when(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.PARTNER_ORDER)).thenReturn(null);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "应用A", null, null,
                EFFECTIVE_TIME, AppMarketAppTestSupport.activityConfig()));
        verify(appMarketAppRepository, never()).save(any());
    }

    @Test
    @DisplayName("配置未知字段拒绝")
    void create_unknownConfigField_rejected() throws Exception {
        AppMarketAppDetailConfig config = new ObjectMapper()
                .readValue("{\"thresholdAmount\":100}", AppMarketAppDetailConfig.class);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "应用A", null, null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("说明放在详细配置中拒绝")
    void create_descriptionInConfig_rejected() throws Exception {
        AppMarketAppDetailConfig config = new ObjectMapper()
                .readValue("{\"description\":\"活动说明\"}", AppMarketAppDetailConfig.class);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.create(1, "应用A", "活动说明", null,
                EFFECTIVE_TIME, config));
        verifyNoInteractions(appMarketAppRepository);
    }

    @Test
    @DisplayName("更新应用: 停用并更新生效时间")
    void update_disable() {
        AppMarketAppDTO existing = AppMarketAppTestSupport.app(5L, AppMarketEnum.AppType.PARTNER_ORDER, null);
        when(appMarketAppRepository.get(5L)).thenReturn(existing);
        LocalDateTime newEffectiveTime = LocalDateTime.of(2026, 12, 2, 0, 0);

        appMarketAppDomain.update(5L, null, "新名称", "新说明", 0, newEffectiveTime,
                AppMarketAppTestSupport.activityConfig());

        verify(appMarketAppRepository).update(argThat(dto ->
                dto.getId().equals(5L)
                        && dto.getAppType() == AppMarketEnum.AppType.PARTNER_ORDER
                        && "新名称".equals(dto.getName())
                        && "新说明".equals(dto.getDescription())
                        && dto.getStatus() == CommonEnum.YesOrNo.NO
                        && newEffectiveTime.equals(dto.getEffectiveTime())));
    }

    @Test
    @DisplayName("更新应用: 修改应用类型拒绝")
    void update_appTypeChanged_rejected() {
        AppMarketAppDTO existing = AppMarketAppTestSupport.app(5L, AppMarketEnum.AppType.PARTNER_ORDER, null);
        when(appMarketAppRepository.get(5L)).thenReturn(existing);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.update(5L, 2, "新名称", null, 1,
                EFFECTIVE_TIME, AppMarketAppTestSupport.activityConfig()));
        verify(appMarketAppRepository, never()).update(any());
    }

    @Test
    @DisplayName("更新应用: 应用不存在拒绝")
    void update_notFound_rejected() {
        when(appMarketAppRepository.get(5L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.update(5L, null, "新名称", null, 1,
                EFFECTIVE_TIME, AppMarketAppTestSupport.activityConfig()));
        verify(appMarketAppRepository, never()).update(any());
    }

    @Test
    @DisplayName("分页转为应用摘要")
    void page_convertsToListItem() {
        AppMarketAppQuery query = new AppMarketAppQuery();
        AppMarketAppDTO app = AppMarketAppTestSupport.app(5L, AppMarketEnum.AppType.PARTNER_ORDER,
                AppMarketAppTestSupport.activityConfig());
        app.setDescription("活动说明");
        Page<AppMarketAppDTO> page = new Page<>();
        page.setRecords(List.of(app));
        when(appMarketAppRepository.page(query)).thenReturn(page);

        Page<AppMarketAppListDTO> result = appMarketAppDomain.page(query);

        assertEquals(1, result.getRecords().size());
        AppMarketAppListDTO item = result.getRecords().get(0);
        assertEquals(5L, item.getId());
        assertEquals("应用5", item.getName());
        assertEquals("活动说明", item.getDescription());
        assertEquals(AppMarketEnum.AppType.PARTNER_ORDER, item.getAppType());
        verifyNoInteractions(appMarketAppGoodsRepository);
    }

    @Test
    @DisplayName("详情: 组装类型基础配置")
    void detail_includesBaseConfig() {
        AppMarketAppDTO existing = AppMarketAppTestSupport.app(5L, AppMarketEnum.AppType.PARTNER_ORDER, null);
        when(appMarketAppRepository.get(5L)).thenReturn(existing);
        AppMarketBaseConfig baseConfig = AppMarketAppTestSupport.baseConfig();
        when(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.PARTNER_ORDER)).thenReturn(baseConfig);

        AppMarketAppDTO result = appMarketAppDomain.detail(5L);

        assertSame(existing, result);
        assertSame(baseConfig, result.getBaseConfig());
        assertEquals("合伙人报单", result.getAppTypeName());
    }

    @Test
    @DisplayName("详情: 类型未配置基础配置返回空")
    void detail_typeConfigMissing_returnsNullBaseConfig() {
        AppMarketAppDTO existing = AppMarketAppTestSupport.app(5L, AppMarketEnum.AppType.ONLINE_STORE_OWNER, null);
        when(appMarketAppRepository.get(5L)).thenReturn(existing);
        when(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.ONLINE_STORE_OWNER)).thenReturn(null);

        AppMarketAppDTO result = appMarketAppDomain.detail(5L);

        assertNull(result.getBaseConfig());
    }

    @Test
    @DisplayName("详情: 应用不存在拒绝")
    void detail_notFound_rejected() {
        when(appMarketAppRepository.get(5L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> appMarketAppDomain.detail(5L));
    }

    @Test
    @DisplayName("详情: 旧配置缺省门店范围归一为全部范围")
    void detail_storeScopeMissing_normalizedToAll() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        AppMarketAppDTO existing = AppMarketAppTestSupport.app(5L, AppMarketEnum.AppType.PARTNER_ORDER, config);
        when(appMarketAppRepository.get(5L)).thenReturn(existing);
        when(appMarketAppGoodsRepository.listByAppId(5L)).thenReturn(List.of());

        AppMarketAppDTO result = appMarketAppDomain.detail(5L);

        assertEquals(AppMarketEnum.StoreScopeType.ALL, result.getDetailConfig().getStoreScopeType());
        assertEquals(0, result.getDetailConfig().getStoreIds().size());
    }

    @Test
    @DisplayName("详情: 全部范围不返回残留门店列表")
    void detail_allScope_clearsStaleStoreIds() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.setStoreScopeType(AppMarketEnum.StoreScopeType.ALL);
        config.setStoreIds(new java.util.ArrayList<>(List.of(3L)));
        AppMarketAppDTO existing = AppMarketAppTestSupport.app(5L, AppMarketEnum.AppType.PARTNER_ORDER, config);
        when(appMarketAppRepository.get(5L)).thenReturn(existing);
        when(appMarketAppGoodsRepository.listByAppId(5L)).thenReturn(List.of());

        AppMarketAppDTO result = appMarketAppDomain.detail(5L);

        assertEquals(AppMarketEnum.StoreScopeType.ALL, result.getDetailConfig().getStoreScopeType());
        assertEquals(0, result.getDetailConfig().getStoreIds().size());
    }
}
