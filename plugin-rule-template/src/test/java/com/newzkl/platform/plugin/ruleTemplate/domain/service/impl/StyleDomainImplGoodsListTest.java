package com.newzkl.platform.plugin.ruleTemplate.domain.service.impl;

import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.StoreApi;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleGoodsDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StyleReq;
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

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 样式统一商品清单测试
 *
 * <p>锁定: 保存样式携带 goodsList 时全量替换并按 (appId, goodsId) 去重,
 * 由 goodsId 去重保序派生商品清单与 SPU 集合; 空列表清空; 未携带保持原值;
 * 一期存量 goodsIdList 在详情查询时兜底转为普通商品条目</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("样式统一商品清单")
class StyleDomainImplGoodsListTest {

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

    private static StyleGoodsDTO goods(Long goodsId, Long appId) {
        StyleGoodsDTO item = new StyleGoodsDTO();
        item.setGoodsId(goodsId);
        item.setAppId(appId);
        return item;
    }

    private static StyleUpdateReq updateReq(List<StyleGoodsDTO> goodsList) {
        StyleUpdateReq req = new StyleUpdateReq();
        req.setCode(STYLE_CODE);
        req.setName("首页");
        req.setGoodsList(goodsList);
        return req;
    }

    @Test
    @DisplayName("混排保存: 去重派生商品清单与SPU, 普通与多应用同商品并存")
    void updateWithMixedGoods_shouldDeriveGoodsAndSpu() {
        when(styleRepository.detail(STYLE_CODE)).thenReturn(new StyleDTO());
        when(storeApi.spuIdsByGoodsIds(CHANNEL_ID, List.of(100L, 101L))).thenReturn(List.of(1001L, 1002L));

        styleDomain.updateByCode(updateReq(List.of(
                goods(100L, null), goods(100L, 11L), goods(100L, 12L), goods(101L, null))));

        ArgumentCaptor<StyleDTO> captor = ArgumentCaptor.forClass(StyleDTO.class);
        verify(styleRepository).update(captor.capture());
        assertEquals(4, captor.getValue().getGoodsList().size());
        assertEquals(List.of(100L, 101L), captor.getValue().getGoodsIdList());
        assertEquals(List.of(1001L, 1002L), captor.getValue().getSpuIdList());
        verify(storeApi).spuIdsByGoodsIds(CHANNEL_ID, List.of(100L, 101L));
    }

    @Test
    @DisplayName("重复条目: 按(appId, goodsId)去重后保存")
    void updateWithDuplicateGoods_shouldDedupe() {
        when(styleRepository.detail(STYLE_CODE)).thenReturn(new StyleDTO());
        when(storeApi.spuIdsByGoodsIds(CHANNEL_ID, List.of(100L))).thenReturn(List.of(1001L));

        styleDomain.updateByCode(updateReq(List.of(goods(100L, 11L), goods(100L, 11L), goods(100L, null))));

        ArgumentCaptor<StyleDTO> captor = ArgumentCaptor.forClass(StyleDTO.class);
        verify(styleRepository).update(captor.capture());
        assertEquals(2, captor.getValue().getGoodsList().size());
        assertEquals(List.of(100L), captor.getValue().getGoodsIdList());
    }

    @Test
    @DisplayName("保存空列表: 清空商品清单与SPU")
    void updateWithEmptyGoods_shouldClear() {
        when(styleRepository.detail(STYLE_CODE)).thenReturn(new StyleDTO());

        styleDomain.updateByCode(updateReq(List.of()));

        ArgumentCaptor<StyleDTO> captor = ArgumentCaptor.forClass(StyleDTO.class);
        verify(styleRepository).update(captor.capture());
        assertEquals(List.of(), captor.getValue().getGoodsList());
        assertEquals(List.of(), captor.getValue().getGoodsIdList());
        assertEquals(List.of(), captor.getValue().getSpuIdList());
        verify(storeApi, never()).spuIdsByGoodsIds(any(), any());
    }

    @Test
    @DisplayName("未携带清单: 保持原值不重算SPU")
    void updateWithoutGoods_shouldKeepExisting() {
        when(styleRepository.detail(STYLE_CODE)).thenReturn(new StyleDTO());

        styleDomain.updateByCode(updateReq(null));

        ArgumentCaptor<StyleDTO> captor = ArgumentCaptor.forClass(StyleDTO.class);
        verify(styleRepository).update(captor.capture());
        assertNull(captor.getValue().getGoodsList());
        assertNull(captor.getValue().getGoodsIdList());
        assertNull(captor.getValue().getSpuIdList());
        verify(storeApi, never()).spuIdsByGoodsIds(any(), any());
    }

    @Test
    @DisplayName("创建样式: 携带清单时同样去重派生")
    void createWithGoods_shouldDerive() {
        com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO template =
                new com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO();
        template.setCode(TEMPLATE_CODE);
        template.setStyleCodeList(new ArrayList<>());
        when(templateRepository.detail(TEMPLATE_CODE)).thenReturn(template);
        when(styleRepository.create(any())).thenAnswer(invocation -> {
            StyleDTO created = invocation.getArgument(0);
            created.setCode(STYLE_CODE);
            return created;
        });
        when(storeApi.spuIdsByGoodsIds(CHANNEL_ID, List.of(100L))).thenReturn(List.of(1001L));

        StyleReq req = new StyleReq();
        req.setTemplateCode(TEMPLATE_CODE);
        req.setName("首页");
        req.setPageType(StoreStyleEnum.PageType.HOME_PAGE);
        req.setGoodsList(List.of(goods(100L, 11L), goods(100L, 11L)));

        styleDomain.create(req);

        ArgumentCaptor<StyleDTO> captor = ArgumentCaptor.forClass(StyleDTO.class);
        verify(styleRepository).create(captor.capture());
        assertEquals(1, captor.getValue().getGoodsList().size());
        assertEquals(List.of(100L), captor.getValue().getGoodsIdList());
        assertEquals(List.of(1001L), captor.getValue().getSpuIdList());
    }

    @Test
    @DisplayName("复制样式: 清单随样式复制")
    void copy_shouldCarryGoodsList() {
        StyleDTO source = new StyleDTO();
        source.setGoodsList(List.of(goods(100L, 11L)));
        when(styleRepository.create(any())).thenAnswer(invocation -> invocation.getArgument(0));

        styleDomain.copy(source, TEMPLATE_CODE);

        ArgumentCaptor<StyleDTO> captor = ArgumentCaptor.forClass(StyleDTO.class);
        verify(styleRepository).create(captor.capture());
        assertEquals(1, captor.getValue().getGoodsList().size());
        assertEquals(11L, captor.getValue().getGoodsList().get(0).getAppId());
        assertEquals(100L, captor.getValue().getGoodsList().get(0).getGoodsId());
    }

    @Test
    @DisplayName("样式详情: 原样返回统一清单")
    void detail_shouldReturnGoodsList() {
        StyleDTO stored = new StyleDTO();
        stored.setGoodsList(List.of(goods(100L, 11L)));
        when(styleRepository.detail(STYLE_CODE)).thenReturn(stored);

        StyleDTO detail = styleDomain.detail(STYLE_CODE);

        assertEquals(1, detail.getGoodsList().size());
        assertEquals(11L, detail.getGoodsList().get(0).getAppId());
        verify(storeApi, never()).spuIdsByGoodsIds(any(), any());
    }

    @Test
    @DisplayName("一期存量: 详情查询按商品清单兜底为普通商品条目")
    void detail_legacyGoodsIdList_shouldAdapt() {
        StyleDTO stored = new StyleDTO();
        stored.setGoodsIdList(List.of(100L, 101L));
        when(styleRepository.detail(STYLE_CODE)).thenReturn(stored);

        StyleDTO detail = styleDomain.detail(STYLE_CODE);

        assertEquals(2, detail.getGoodsList().size());
        assertEquals(100L, detail.getGoodsList().get(0).getGoodsId());
        assertNull(detail.getGoodsList().get(0).getAppId());
        assertEquals(101L, detail.getGoodsList().get(1).getGoodsId());
    }
}
