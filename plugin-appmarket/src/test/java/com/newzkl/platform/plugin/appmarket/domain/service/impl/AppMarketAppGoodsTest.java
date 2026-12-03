package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppGoodsRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketRewardRuleTemplateRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketTypeConfigDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDetailConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppGoodsDTO;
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
 * 应用商品关系测试
 *
 * @author noah
 */
@DisplayName("应用商品关系")
@ExtendWith(MockitoExtension.class)
class AppMarketAppGoodsTest {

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
        lenient().when(appMarketTypeConfigDomain.baseConfig(any(AppMarketEnum.AppType.class)))
                .thenReturn(AppMarketAppTestSupport.baseConfig());
    }

    private AppMarketAppDTO saveActivity(AppMarketAppDetailConfig config) {
        when(appMarketAppRepository.save(any())).thenReturn(100L);
        appMarketAppDomain.create(1, "活动A", null, null, EFFECTIVE_TIME, config);
        ArgumentCaptor<AppMarketAppDTO> captor = ArgumentCaptor.forClass(AppMarketAppDTO.class);
        verify(appMarketAppRepository).save(captor.capture());
        return captor.getValue();
    }

    private AppMarketAppDTO saveTemplate(AppMarketAppDetailConfig config) {
        when(appMarketTypeConfigDomain.baseConfig(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE))
                .thenReturn(AppMarketAppTestSupport.baseConfig());
        when(appMarketAppRepository.save(any())).thenReturn(200L);
        appMarketAppDomain.create(3, "默认模板", null, null, EFFECTIVE_TIME, config);
        ArgumentCaptor<AppMarketAppDTO> captor = ArgumentCaptor.forClass(AppMarketAppDTO.class);
        verify(appMarketAppRepository).save(captor.capture());
        return captor.getValue();
    }

    @SuppressWarnings("unchecked")
    private List<AppMarketAppGoodsDTO> capturedRows() {
        ArgumentCaptor<List<AppMarketAppGoodsDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(appMarketAppGoodsRepository).batchSave(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("活动商品落关系表并剥离 JSON")
    void create_activityGoods_persistsAndStrips() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.getRewardScopes().get(0).setStoreGoodsIds(List.of(3L, 1L, 3L, 2L));

        AppMarketAppDTO saved = saveActivity(config);

        assertNull(saved.getDetailConfig().getRewardScopes().get(0).getStoreGoodsIds());
        List<AppMarketAppGoodsDTO> rows = capturedRows();
        assertEquals(List.of(3L, 1L, 2L), rows.stream().map(AppMarketAppGoodsDTO::getGoodsId).toList());
        assertTrue(rows.stream().allMatch(row -> row.getAppId().equals(100L)));
    }

    @Test
    @DisplayName("模板指定商品落关系表")
    void create_templateSpecifiedGoods_persists() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.templateConfig();
        config.setRewardScopes(List.of(AppMarketAppTestSupport.templateScope(
                AppMarketEnum.RewardScopeType.GOODS, List.of(5L, 6L))));

        AppMarketAppDTO saved = saveTemplate(config);

        assertNull(saved.getDetailConfig().getRewardScopes().get(0).getStoreGoodsIds());
        List<AppMarketAppGoodsDTO> rows = capturedRows();
        assertEquals(List.of(5L, 6L), rows.stream().map(AppMarketAppGoodsDTO::getGoodsId).toList());
    }

    @Test
    @DisplayName("普通区间不产生商品关系")
    void create_normalScope_noGoodsRows() {
        saveTemplate(AppMarketAppTestSupport.templateConfig());

        verify(appMarketAppGoodsRepository, never()).batchSave(anyList());
    }

    @Test
    @DisplayName("编辑活动整体替换商品关系")
    void update_activityReplacesGoods() {
        AppMarketAppDTO existing = AppMarketAppTestSupport.app(5L, AppMarketEnum.AppType.PARTNER_ORDER,
                AppMarketAppTestSupport.activityConfig());
        when(appMarketAppRepository.get(5L)).thenReturn(existing);
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.getRewardScopes().get(0).setStoreGoodsIds(List.of(9L));

        appMarketAppDomain.update(5L, null, "活动A", null, null, EFFECTIVE_TIME, config);

        verify(appMarketAppGoodsRepository).deleteByAppId(5L);
        List<AppMarketAppGoodsDTO> rows = capturedRows();
        assertEquals(List.of(9L), rows.stream().map(AppMarketAppGoodsDTO::getGoodsId).toList());
    }

    @Test
    @DisplayName("模板移除指定商品区间时清空关系")
    void update_templateRemovesSpecifiedScope_clearsRows() {
        AppMarketAppDTO existing = AppMarketAppTestSupport.app(5L,
                AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, AppMarketAppTestSupport.templateConfig());
        when(appMarketAppRepository.get(5L)).thenReturn(existing);

        appMarketAppDomain.update(5L, null, "默认模板", null, null, EFFECTIVE_TIME,
                AppMarketAppTestSupport.templateConfig());

        verify(appMarketAppGoodsRepository).deleteByAppId(5L);
        verify(appMarketAppGoodsRepository, never()).batchSave(anyList());
    }

    @Test
    @DisplayName("活动商品为空拒绝且不触碰关系表")
    void update_activityEmptyGoods_rejected() {
        AppMarketAppDTO existing = AppMarketAppTestSupport.app(5L, AppMarketEnum.AppType.PARTNER_ORDER,
                AppMarketAppTestSupport.activityConfig());
        when(appMarketAppRepository.get(5L)).thenReturn(existing);
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.activityConfig();
        config.getRewardScopes().get(0).setStoreGoodsIds(List.of());

        assertThrows(BusinessException.class, () -> appMarketAppDomain.update(5L, null, "活动A", null, null,
                EFFECTIVE_TIME, config));

        verify(appMarketAppRepository, never()).update(any());
        verifyNoInteractions(appMarketAppGoodsRepository);
    }

    @Test
    @DisplayName("详情按序回填活动商品")
    void detail_fillsActivityGoods() {
        AppMarketAppDTO existing = AppMarketAppTestSupport.app(5L, AppMarketEnum.AppType.PARTNER_ORDER,
                AppMarketAppTestSupport.activityConfig());
        when(appMarketAppRepository.get(5L)).thenReturn(existing);
        AppMarketAppGoodsDTO first = goodsRow(5L, 3L);
        AppMarketAppGoodsDTO second = goodsRow(5L, 1L);
        when(appMarketAppGoodsRepository.listByAppId(5L)).thenReturn(List.of(first, second));

        AppMarketAppDTO result = appMarketAppDomain.detail(5L);

        assertEquals(List.of(3L, 1L), result.getDetailConfig().getRewardScopes().get(0).getStoreGoodsIds());
    }

    @Test
    @DisplayName("详情回填模板指定商品")
    void detail_fillsTemplateSpecifiedGoods() {
        AppMarketAppDetailConfig config = AppMarketAppTestSupport.templateConfig();
        config.setRewardScopes(List.of(AppMarketAppTestSupport.templateScope(
                AppMarketEnum.RewardScopeType.GOODS, List.of(5L))));
        AppMarketAppDTO existing = AppMarketAppTestSupport.app(5L,
                AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, config);
        when(appMarketAppRepository.get(5L)).thenReturn(existing);
        when(appMarketAppGoodsRepository.listByAppId(5L)).thenReturn(List.of(
                goodsRow(5L, 5L)));

        AppMarketAppDTO result = appMarketAppDomain.detail(5L);

        assertEquals(List.of(5L), result.getDetailConfig().getRewardScopes().get(0).getStoreGoodsIds());
    }

    @Test
    @DisplayName("分页批量回填商品")
    void page_fillsGoods() {
        AppMarketAppQuery query = new AppMarketAppQuery();
        Page<AppMarketAppDTO> page = new Page<>();
        page.setRecords(List.of(AppMarketAppTestSupport.app(1L, AppMarketEnum.AppType.PARTNER_ORDER,
                AppMarketAppTestSupport.activityConfig())));
        when(appMarketAppRepository.page(query)).thenReturn(page);
        when(appMarketAppGoodsRepository.listByAppIds(List.of(1L))).thenReturn(List.of(
                goodsRow(1L, 2L),
                goodsRow(1L, 1L)));

        Page<AppMarketAppDTO> result = appMarketAppDomain.page(query);

        assertEquals(List.of(2L, 1L), result.getRecords().get(0).getDetailConfig()
                .getRewardScopes().get(0).getStoreGoodsIds());
    }

    @Test
    @DisplayName("分页空页不查商品关系")
    void page_emptyRecords_noGoodsQuery() {
        AppMarketAppQuery query = new AppMarketAppQuery();
        when(appMarketAppRepository.page(query)).thenReturn(new Page<>());

        appMarketAppDomain.page(query);

        verifyNoInteractions(appMarketAppGoodsRepository);
    }

    @Test
    @DisplayName("无配置应用详情不查商品关系")
    void detail_withoutConfig_skipsGoods() {
        AppMarketAppDTO existing = AppMarketAppTestSupport.app(5L, AppMarketEnum.AppType.PARTNER_ORDER, null);
        when(appMarketAppRepository.get(5L)).thenReturn(existing);

        AppMarketAppDTO result = appMarketAppDomain.detail(5L);

        assertNull(result.getDetailConfig());
        verifyNoInteractions(appMarketAppGoodsRepository);
    }

    private AppMarketAppGoodsDTO goodsRow(Long appId, Long goodsId) {
        AppMarketAppGoodsDTO row = new AppMarketAppGoodsDTO();
        row.setAppId(appId);
        row.setGoodsId(goodsId);
        return row;
    }
}
