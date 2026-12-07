package com.newzkl.platform.plugin.ruleTemplate.domain.service.impl;

import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.StoreApi;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleActivityGoodsDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StyleUpdateReq;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 样式应用级卡片上下文测试
 *
 * <p>锁定: 保存样式携带 activityGoodsList 时按 goodsId 去重派生商品清单并解析 SPU;
 * 空列表清空; 未携带保持原值; 复制与详情透传</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("样式应用级卡片上下文")
class StyleDomainImplActivityGoodsTest {

    /**
     * 当前渠道商账号ID
     */
    private static final Long CHANNEL_ID = 2001L;

    /**
     * 样式编码
     */
    private static final String STYLE_CODE = "ST-1";

    /**
     * 模板编码
     */
    private static final String TEMPLATE_CODE = "TPL-1";

    @Mock
    private StyleRepository styleRepository;

    @Mock
    private StoreStyleTemplateRepository templateRepository;

    @Mock
    private StoreApi storeApi;

    private StyleDomainImpl styleDomain;

    @BeforeEach
    void setUp() {
        styleDomain = new StyleDomainImpl(styleRepository, templateRepository, storeApi);
        SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, String.valueOf(CHANNEL_ID));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.remove();
    }

    private static StyleActivityGoodsDTO activityGoods(Long appId, Long goodsId) {
        StyleActivityGoodsDTO item = new StyleActivityGoodsDTO();
        item.setAppId(appId);
        item.setGoodsId(goodsId);
        return item;
    }

    @Test
    @DisplayName("保存携带卡片上下文: 去重派生商品清单并解析SPU")
    void updateWithActivityGoods_shouldDeriveGoodsList() {
        when(styleRepository.detail(STYLE_CODE)).thenReturn(new StyleDTO());
        when(storeApi.spuIdsByGoodsIds(CHANNEL_ID, List.of(100L, 101L))).thenReturn(List.of(1001L, 1002L));

        StyleUpdateReq req = new StyleUpdateReq();
        req.setCode(STYLE_CODE);
        req.setActivityGoodsList(List.of(
                activityGoods(11L, 100L), activityGoods(12L, 100L), activityGoods(11L, 101L)));

        styleDomain.updateByCode(req);

        ArgumentCaptor<StyleDTO> captor = ArgumentCaptor.forClass(StyleDTO.class);
        verify(styleRepository).update(captor.capture());
        assertEquals(3, captor.getValue().getActivityGoodsList().size());
        assertEquals(List.of(100L, 101L), captor.getValue().getGoodsIdList());
        assertEquals(List.of(1001L, 1002L), captor.getValue().getSpuIdList());
        verify(storeApi).spuIdsByGoodsIds(CHANNEL_ID, List.of(100L, 101L));
    }

    @Test
    @DisplayName("保存空卡片上下文: 清空商品清单")
    void updateWithEmptyActivityGoods_shouldClearGoodsList() {
        when(styleRepository.detail(STYLE_CODE)).thenReturn(new StyleDTO());
        when(storeApi.spuIdsByGoodsIds(CHANNEL_ID, List.of())).thenReturn(List.of());

        StyleUpdateReq req = new StyleUpdateReq();
        req.setCode(STYLE_CODE);
        req.setActivityGoodsList(List.of());

        styleDomain.updateByCode(req);

        ArgumentCaptor<StyleDTO> captor = ArgumentCaptor.forClass(StyleDTO.class);
        verify(styleRepository).update(captor.capture());
        assertEquals(List.of(), captor.getValue().getActivityGoodsList());
        assertEquals(List.of(), captor.getValue().getGoodsIdList());
    }

    @Test
    @DisplayName("保存未携带卡片上下文: 保持原值")
    void updateWithoutActivityGoods_shouldKeepExisting() {
        when(styleRepository.detail(STYLE_CODE)).thenReturn(new StyleDTO());

        StyleUpdateReq req = new StyleUpdateReq();
        req.setCode(STYLE_CODE);
        req.setGoodsIdList(List.of(100L));

        styleDomain.updateByCode(req);

        ArgumentCaptor<StyleDTO> captor = ArgumentCaptor.forClass(StyleDTO.class);
        verify(styleRepository).update(captor.capture());
        assertNull(captor.getValue().getActivityGoodsList());
        assertEquals(List.of(100L), captor.getValue().getGoodsIdList());
    }

    @Test
    @DisplayName("复制样式: 卡片上下文随之复制")
    void copy_shouldCarryActivityGoods() {
        StyleDTO source = new StyleDTO();
        source.setActivityGoodsList(List.of(activityGoods(11L, 100L)));
        when(styleRepository.create(any())).thenAnswer(invocation -> invocation.getArgument(0));

        styleDomain.copy(source, TEMPLATE_CODE);

        ArgumentCaptor<StyleDTO> captor = ArgumentCaptor.forClass(StyleDTO.class);
        verify(styleRepository).create(captor.capture());
        assertEquals(1, captor.getValue().getActivityGoodsList().size());
        assertEquals(11L, captor.getValue().getActivityGoodsList().get(0).getAppId());
        assertEquals(100L, captor.getValue().getActivityGoodsList().get(0).getGoodsId());
    }

    @Test
    @DisplayName("样式详情: 原样返回卡片上下文")
    void detail_shouldReturnActivityGoods() {
        StyleDTO stored = new StyleDTO();
        stored.setActivityGoodsList(List.of(activityGoods(11L, 100L)));
        when(styleRepository.detail(STYLE_CODE)).thenReturn(stored);

        StyleDTO detail = styleDomain.detail(STYLE_CODE);

        assertEquals(1, detail.getActivityGoodsList().size());
        assertEquals(11L, detail.getActivityGoodsList().get(0).getAppId());
        verify(storeApi, never()).spuIdsByGoodsIds(any(), any());
    }
}
