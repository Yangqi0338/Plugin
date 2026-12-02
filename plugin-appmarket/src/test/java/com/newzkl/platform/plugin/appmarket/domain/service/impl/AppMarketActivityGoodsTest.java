package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketActivityGoodsRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketActivityRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketTypeConfigDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketActivityConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketActivityDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketActivityGoodsDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketActivityQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 应用活动商品关系测试
 *
 * @author noah
 */
@DisplayName("应用活动商品关系")
@ExtendWith(MockitoExtension.class)
class AppMarketActivityGoodsTest {

    @Mock
    private AppMarketActivityRepository appMarketActivityRepository;

    @Mock
    private AppMarketActivityGoodsRepository appMarketActivityGoodsRepository;

    @Mock
    private AppMarketTypeConfigDomain appMarketTypeConfigDomain;

    @InjectMocks
    private AppMarketActivityDomainImpl appMarketActivityDomain;

    private AppMarketActivityConfig goodsConfig(List<Long> goodsIds) {
        AppMarketActivityConfig config = new AppMarketActivityConfig();
        config.setStoreGoodsIds(goodsIds);
        return config;
    }

    private AppMarketActivityDTO activity(Long id, AppMarketActivityConfig config) {
        AppMarketActivityDTO activity = new AppMarketActivityDTO();
        activity.setId(id);
        activity.setAppType(AppMarketEnum.AppType.PARTNER_ORDER);
        activity.setName("活动A");
        activity.setStatus(AppMarketEnum.Status.ENABLED);
        activity.setDetailConfig(config);
        return activity;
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
    @DisplayName("创建活动: 商品落关系表且 JSON 配置不存商品 ID")
    void create_persistsGoodsRowsAndStripsJson() {
        when(appMarketActivityRepository.save(any())).thenReturn(100L);

        appMarketActivityDomain.create(1, "活动A", null, goodsConfig(Arrays.asList(3L, 1L, 3L, 2L)));

        ArgumentCaptor<AppMarketActivityDTO> activityCaptor = ArgumentCaptor.forClass(AppMarketActivityDTO.class);
        verify(appMarketActivityRepository).save(activityCaptor.capture());
        assertNull(activityCaptor.getValue().getDetailConfig().getStoreGoodsIds());
        assertIterableEquals(List.of(3L, 1L, 2L), capturedGoodsIds(100L));
    }

    @Test
    @DisplayName("创建活动: 无配置不写商品关系")
    void create_withoutConfig_skipsGoodsWrite() {
        when(appMarketActivityRepository.save(any())).thenReturn(1L);

        appMarketActivityDomain.create(1, "活动A", null, null);

        verifyNoInteractions(appMarketActivityGoodsRepository);
    }

    @Test
    @DisplayName("创建活动: 空商品集合不写商品关系")
    void create_emptyGoods_skipsGoodsWrite() {
        when(appMarketActivityRepository.save(any())).thenReturn(1L);

        appMarketActivityDomain.create(1, "活动A", null, goodsConfig(List.of()));

        verifyNoInteractions(appMarketActivityGoodsRepository);
    }

    @Test
    @DisplayName("编辑活动: 商品关系删旧插新")
    void update_replacesGoodsRows() {
        when(appMarketActivityRepository.get(5L)).thenReturn(activity(5L, null));

        appMarketActivityDomain.update(5L, null, "活动A", null, goodsConfig(List.of(9L)));

        InOrder order = inOrder(appMarketActivityGoodsRepository);
        order.verify(appMarketActivityGoodsRepository).deleteByActivityId(5L);
        order.verify(appMarketActivityGoodsRepository).batchSave(anyList());
        assertIterableEquals(List.of(9L), capturedGoodsIds(5L));
    }

    @Test
    @DisplayName("编辑活动: 空商品集合清空原关系")
    void update_emptyGoods_clearsRows() {
        when(appMarketActivityRepository.get(5L)).thenReturn(activity(5L, null));

        appMarketActivityDomain.update(5L, null, "活动A", null, goodsConfig(List.of()));

        verify(appMarketActivityGoodsRepository).deleteByActivityId(5L);
        verify(appMarketActivityGoodsRepository, never()).batchSave(any());
    }

    @Test
    @DisplayName("编辑活动: 校验失败不触碰活动与商品关系")
    void update_invalidConfig_noPersistence() {
        when(appMarketActivityRepository.get(5L)).thenReturn(activity(5L, null));
        AppMarketActivityConfig config = goodsConfig(List.of(1L));
        config.setCciRatio(new BigDecimal("1.5"));

        assertThrows(BusinessException.class,
                () -> appMarketActivityDomain.update(5L, null, "活动A", null, config));

        verify(appMarketActivityRepository, never()).update(any());
        verifyNoInteractions(appMarketActivityGoodsRepository);
    }

    @Test
    @DisplayName("详情: 按序返回商品集合")
    void detail_returnsGoodsInOrder() {
        when(appMarketActivityRepository.get(5L))
                .thenReturn(activity(5L, new AppMarketActivityConfig()));
        when(appMarketActivityGoodsRepository.listGoodsIdsByActivityId(5L))
                .thenReturn(List.of(3L, 1L, 2L));

        AppMarketActivityDTO result = appMarketActivityDomain.detail(5L);

        assertIterableEquals(List.of(3L, 1L, 2L), result.getDetailConfig().getStoreGoodsIds());
    }

    @Test
    @DisplayName("详情: 无配置活动不查商品关系")
    void detail_withoutConfig_skipsGoodsQuery() {
        when(appMarketActivityRepository.get(5L)).thenReturn(activity(5L, null));

        AppMarketActivityDTO result = appMarketActivityDomain.detail(5L);

        assertNull(result.getDetailConfig());
        verifyNoInteractions(appMarketActivityGoodsRepository);
    }

    @Test
    @DisplayName("分页: 仅对有配置活动批量组装商品集合")
    void page_assemblesGoodsForConfiguredActivities() {
        AppMarketActivityQuery query = new AppMarketActivityQuery();
        Page<AppMarketActivityDTO> page = new Page<>();
        AppMarketActivityDTO configured = activity(1L, new AppMarketActivityConfig());
        AppMarketActivityDTO emptyConfig = activity(2L, null);
        page.setRecords(List.of(configured, emptyConfig));
        when(appMarketActivityRepository.page(query)).thenReturn(page);
        AppMarketActivityGoodsDTO row1 = new AppMarketActivityGoodsDTO();
        row1.setActivityId(1L);
        row1.setGoodsId(2L);
        AppMarketActivityGoodsDTO row2 = new AppMarketActivityGoodsDTO();
        row2.setActivityId(1L);
        row2.setGoodsId(1L);
        when(appMarketActivityGoodsRepository.listByActivityIds(List.of(1L)))
                .thenReturn(List.of(row1, row2));

        Page<AppMarketActivityDTO> result = appMarketActivityDomain.page(query);

        assertIterableEquals(List.of(2L, 1L), result.getRecords().get(0).getDetailConfig().getStoreGoodsIds());
        assertNull(result.getRecords().get(1).getDetailConfig());
    }

    @Test
    @DisplayName("分页: 空页不查商品关系")
    void page_emptyRecords_skipsGoodsQuery() {
        AppMarketActivityQuery query = new AppMarketActivityQuery();
        when(appMarketActivityRepository.page(query)).thenReturn(new Page<>());

        appMarketActivityDomain.page(query);

        verifyNoInteractions(appMarketActivityGoodsRepository);
    }
}
