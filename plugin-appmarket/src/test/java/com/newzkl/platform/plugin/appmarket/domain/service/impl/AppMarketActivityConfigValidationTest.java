package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketActivityGoodsRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketActivityRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketTypeConfigDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketActivityConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketActivityDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketActivityGoodsDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.CciLevelRatio;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 应用活动通用详细配置校验测试
 *
 * @author noah
 */
@DisplayName("应用活动通用配置")
@ExtendWith(MockitoExtension.class)
class AppMarketActivityConfigValidationTest {

    @Mock
    private AppMarketActivityRepository appMarketActivityRepository;

    @Mock
    private AppMarketActivityGoodsRepository appMarketActivityGoodsRepository;

    @Mock
    private AppMarketTypeConfigDomain appMarketTypeConfigDomain;

    @InjectMocks
    private AppMarketActivityDomainImpl appMarketActivityDomain;

    private CciLevelRatio levelRatio(Integer level, String ratio) {
        CciLevelRatio item = new CciLevelRatio();
        item.setLevel(level);
        item.setRatio(ratio == null ? null : new BigDecimal(ratio));
        return item;
    }

    private AppMarketActivityConfig config(List<Long> goodsIds, String cciRatio, String directCommissionRatio,
                                           Money thresholdAmount, List<CciLevelRatio> levelRatios) {
        AppMarketActivityConfig config = new AppMarketActivityConfig();
        config.setStoreGoodsIds(goodsIds);
        config.setCciRatio(cciRatio == null ? null : new BigDecimal(cciRatio));
        config.setDirectCommissionRatio(directCommissionRatio == null ? null : new BigDecimal(directCommissionRatio));
        config.setThresholdAmount(thresholdAmount);
        config.setCciRatioList(levelRatios);
        return config;
    }

    private AppMarketActivityDTO savedActivity(AppMarketActivityConfig config) {
        when(appMarketActivityRepository.save(any())).thenReturn(1L);
        appMarketActivityDomain.create(1, "活动A", null, config);
        ArgumentCaptor<AppMarketActivityDTO> captor = ArgumentCaptor.forClass(AppMarketActivityDTO.class);
        verify(appMarketActivityRepository).save(captor.capture());
        return captor.getValue();
    }

    private List<Long> capturedGoodsIds(Long activityId) {
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<AppMarketActivityGoodsDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(appMarketActivityGoodsRepository).batchSave(captor.capture());
        List<AppMarketActivityGoodsDTO> rows = captor.getValue();
        assertTrue(rows.stream().allMatch(row -> activityId.equals(row.getActivityId())));
        return rows.stream().map(AppMarketActivityGoodsDTO::getGoodsId).toList();
    }

    @Test
    @DisplayName("合伙人风格配置可保存")
    void create_partnerStyle_saves() {
        AppMarketActivityDTO saved = savedActivity(config(List.of(1L, 2L), "0.2", "0.1", null, null));

        assertNull(saved.getDetailConfig().getStoreGoodsIds());
        assertIterableEquals(List.of(1L, 2L), capturedGoodsIds(1L));
        assertTrue(saved.getDetailConfig().getCciRatio().compareTo(new BigDecimal("0.2")) == 0);
        assertTrue(saved.getDetailConfig().getDirectCommissionRatio().compareTo(new BigDecimal("0.1")) == 0);
        assertNull(saved.getDetailConfig().getThresholdAmount());
        assertNull(saved.getDetailConfig().getCciRatioList());
    }

    @Test
    @DisplayName("店主风格配置可保存")
    void create_storeOwnerStyle_saves() {
        AppMarketActivityDTO saved = savedActivity(config(List.of(1L, 2L), null, null,
                Money.of(2000000L), List.of(levelRatio(0, "0.2"), levelRatio(1, "0.2"), levelRatio(2, "0.05"))));

        assertEquals(2000000L, saved.getDetailConfig().getThresholdAmount().getCent());
        assertEquals(3, saved.getDetailConfig().getCciRatioList().size());
        assertNull(saved.getDetailConfig().getCciRatio());
    }

    @Test
    @DisplayName("空配置可保存")
    void create_emptyConfig_saves() {
        AppMarketActivityDTO saved = savedActivity(null);

        assertNull(saved.getDetailConfig());
    }

    @Test
    @DisplayName("0 值与空列表可保存")
    void create_zeroValues_saves() {
        AppMarketActivityDTO saved = savedActivity(config(List.of(), "0", "0", Money.ZERO, List.of()));

        assertTrue(saved.getDetailConfig().getCciRatio().compareTo(BigDecimal.ZERO) == 0);
        assertTrue(saved.getDetailConfig().getDirectCommissionRatio().compareTo(BigDecimal.ZERO) == 0);
        assertEquals(0L, saved.getDetailConfig().getThresholdAmount().getCent());
        assertTrue(saved.getDetailConfig().getCciRatioList().isEmpty());
    }

    @Test
    @DisplayName("比例小于 0 拒绝")
    void create_ratioBelowZero_rejected() {
        assertThrows(BusinessException.class,
                () -> appMarketActivityDomain.create(1, "活动A", null, config(List.of(1L), "-0.01", null, null, null)));
        verifyNoInteractions(appMarketActivityRepository);
        verifyNoInteractions(appMarketActivityGoodsRepository);
    }

    @Test
    @DisplayName("比例大于 1 拒绝")
    void create_ratioAboveOne_rejected() {
        assertThrows(BusinessException.class,
                () -> appMarketActivityDomain.create(1, "活动A", null, config(List.of(1L), null, "1.01", null, null)));
        verifyNoInteractions(appMarketActivityRepository);
        verifyNoInteractions(appMarketActivityGoodsRepository);
    }

    @Test
    @DisplayName("门槛为负拒绝")
    void create_negativeThreshold_rejected() {
        assertThrows(BusinessException.class,
                () -> appMarketActivityDomain.create(1, "活动A", null,
                        config(List.of(1L), null, null, Money.of(-1L), null)));
        verifyNoInteractions(appMarketActivityRepository);
        verifyNoInteractions(appMarketActivityGoodsRepository);
    }

    @Test
    @DisplayName("CCI 等级重复拒绝")
    void create_duplicateLevel_rejected() {
        assertThrows(BusinessException.class,
                () -> appMarketActivityDomain.create(1, "活动A", null,
                        config(List.of(1L), null, null, null, List.of(levelRatio(1, "0.2"), levelRatio(1, "0.1")))));
        verifyNoInteractions(appMarketActivityRepository);
        verifyNoInteractions(appMarketActivityGoodsRepository);
    }

    @Test
    @DisplayName("CCI 等级为负拒绝")
    void create_negativeLevel_rejected() {
        assertThrows(BusinessException.class,
                () -> appMarketActivityDomain.create(1, "活动A", null,
                        config(List.of(1L), null, null, null, List.of(levelRatio(-1, "0.2")))));
        verifyNoInteractions(appMarketActivityRepository);
        verifyNoInteractions(appMarketActivityGoodsRepository);
    }

    @Test
    @DisplayName("CCI 等级或比例为空拒绝")
    void create_nullLevelOrRatio_rejected() {
        assertThrows(BusinessException.class,
                () -> appMarketActivityDomain.create(1, "活动A", null,
                        config(List.of(1L), null, null, null, List.of(levelRatio(null, "0.2")))));
        assertThrows(BusinessException.class,
                () -> appMarketActivityDomain.create(1, "活动A", null,
                        config(List.of(1L), null, null, null, List.of(levelRatio(1, null)))));
        verifyNoInteractions(appMarketActivityRepository);
        verifyNoInteractions(appMarketActivityGoodsRepository);
    }

    @Test
    @DisplayName("商品集合去重保序")
    void create_goodsDeduplicated() {
        AppMarketActivityDTO saved = savedActivity(config(Arrays.asList(3L, 1L, 3L, 2L), null, null, null, null));

        assertNull(saved.getDetailConfig().getStoreGoodsIds());
        assertIterableEquals(List.of(3L, 1L, 2L), capturedGoodsIds(1L));
    }

    @Test
    @DisplayName("商品集合含空元素拒绝")
    void create_nullGoodsId_rejected() {
        assertThrows(BusinessException.class,
                () -> appMarketActivityDomain.create(1, "活动A", null,
                        config(Arrays.asList(1L, null), null, null, null, null)));
        verifyNoInteractions(appMarketActivityRepository);
        verifyNoInteractions(appMarketActivityGoodsRepository);
    }

    @Test
    @DisplayName("未知配置字段拒绝")
    void create_unknownField_rejected() throws Exception {
        AppMarketActivityConfig config = new ObjectMapper().readValue(
                "{\"storeGoodsIds\":[1],\"monthlyDividendRatio\":0.05}", AppMarketActivityConfig.class);

        assertEquals(Set.of("monthlyDividendRatio"), config.getUnknownFields().keySet());
        assertThrows(BusinessException.class, () -> appMarketActivityDomain.create(1, "活动A", null, config));
        verifyNoInteractions(appMarketActivityRepository);
        verifyNoInteractions(appMarketActivityGoodsRepository);
    }

    @Test
    @DisplayName("编辑整体替换配置, 不做字段合并")
    void update_replacesWholeConfig() {
        AppMarketActivityDTO existing = new AppMarketActivityDTO();
        existing.setId(5L);
        existing.setAppType(AppMarketEnum.AppType.PARTNER_ORDER);
        existing.setName("活动A");
        existing.setStatus(AppMarketEnum.Status.ENABLED);
        existing.setDetailConfig(config(List.of(1L), "0.2", "0.1", null, null));
        when(appMarketActivityRepository.get(5L)).thenReturn(existing);

        AppMarketActivityConfig replacement = config(List.of(9L), null, null, null, null);
        appMarketActivityDomain.update(5L, null, "活动A", 1, replacement);

        ArgumentCaptor<AppMarketActivityDTO> captor = ArgumentCaptor.forClass(AppMarketActivityDTO.class);
        verify(appMarketActivityRepository).update(captor.capture());
        assertNull(captor.getValue().getDetailConfig().getStoreGoodsIds());
        assertNull(captor.getValue().getDetailConfig().getCciRatio());
        verify(appMarketActivityGoodsRepository).deleteByActivityId(5L);
        assertIterableEquals(List.of(9L), capturedGoodsIds(5L));
    }

    @Test
    @DisplayName("校验失败不落库")
    void update_invalidConfig_notPersisted() {
        AppMarketActivityDTO existing = new AppMarketActivityDTO();
        existing.setId(5L);
        existing.setAppType(AppMarketEnum.AppType.PARTNER_ORDER);
        existing.setName("活动A");
        existing.setStatus(AppMarketEnum.Status.ENABLED);
        when(appMarketActivityRepository.get(5L)).thenReturn(existing);

        assertThrows(BusinessException.class,
                () -> appMarketActivityDomain.update(5L, null, "活动A", 1,
                        config(List.of(1L), "1.5", null, null, null)));
        verify(appMarketActivityRepository, never()).update(any());
        verifyNoInteractions(appMarketActivityGoodsRepository);
    }
}
