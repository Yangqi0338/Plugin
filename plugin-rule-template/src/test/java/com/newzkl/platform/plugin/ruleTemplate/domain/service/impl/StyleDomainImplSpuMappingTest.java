package com.newzkl.platform.plugin.ruleTemplate.domain.service.impl;

import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.StoreApi;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleGoodsDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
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
 * 样式商品 SPU 映射测试
 *
 * <p>锁定: 保存样式时按当前渠道商把铺货记录ID解析为SPU集合; 未携带商品清单的更新
 * 不得清空既有SPU集合</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("样式商品SPU映射")
class StyleDomainImplSpuMappingTest {

    /** 当前渠道商账号ID */
    private static final Long CHANNEL_ID = 2001L;
    /** 模板编码 */
    private static final String TEMPLATE_CODE = "TPL-1";
    /** 样式编码 */
    private static final String STYLE_CODE = "ST-1";
    /** 铺货记录ID集合 */
    private static final List<Long> GOODS_IDS = List.of(11L, 12L);
    /** SPU ID集合 */
    private static final List<Long> SPU_IDS = List.of(101L, 102L);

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

    @Test
    @DisplayName("创建样式: 按当前渠道商解析并保存SPU集合")
    void shouldResolveSpuIdsOnCreate() {
        StoreStyleTemplateDTO template = new StoreStyleTemplateDTO();
        template.setCode(TEMPLATE_CODE);
        template.setStyleCodeList(new ArrayList<>());
        when(templateRepository.detail(TEMPLATE_CODE)).thenReturn(template);
        when(storeApi.spuIdsByGoodsIds(CHANNEL_ID, GOODS_IDS)).thenReturn(SPU_IDS);
        when(styleRepository.create(any())).thenAnswer(invocation -> {
            StyleDTO created = invocation.getArgument(0);
            created.setCode(STYLE_CODE);
            return created;
        });

        StyleReq req = new StyleReq();
        req.setTemplateCode(TEMPLATE_CODE);
        req.setName("首页");
        req.setPageType(StoreStyleEnum.PageType.HOME_PAGE);
        req.setGoodsList(goodsList(GOODS_IDS));

        styleDomain.create(req);

        ArgumentCaptor<StyleDTO> captor = ArgumentCaptor.forClass(StyleDTO.class);
        verify(styleRepository).create(captor.capture());
        assertEquals(SPU_IDS, captor.getValue().getSpuIdList());
        verify(storeApi).spuIdsByGoodsIds(CHANNEL_ID, GOODS_IDS);
    }

    @Test
    @DisplayName("更新样式携带商品清单: 重算SPU集合")
    void shouldResolveSpuIdsOnUpdateWithGoods() {
        when(styleRepository.detail(STYLE_CODE)).thenReturn(new StyleDTO());
        when(storeApi.spuIdsByGoodsIds(CHANNEL_ID, GOODS_IDS)).thenReturn(SPU_IDS);

        styleDomain.updateByCode(updateReq(GOODS_IDS));

        ArgumentCaptor<StyleDTO> captor = ArgumentCaptor.forClass(StyleDTO.class);
        verify(styleRepository).update(captor.capture());
        assertEquals(SPU_IDS, captor.getValue().getSpuIdList());
    }

    @Test
    @DisplayName("更新样式未携带商品清单: 不清空SPU集合")
    void shouldKeepSpuIdsWhenGoodsAbsent() {
        when(styleRepository.detail(STYLE_CODE)).thenReturn(new StyleDTO());

        styleDomain.updateByCode(updateReq(null));

        ArgumentCaptor<StyleDTO> captor = ArgumentCaptor.forClass(StyleDTO.class);
        verify(styleRepository).update(captor.capture());
        assertNull(captor.getValue().getSpuIdList());
        verify(storeApi, never()).spuIdsByGoodsIds(any(), any());
    }

    /**
     * 构建样式更新入参
     *
     * @param goodsIds 铺货记录ID集合, 可为空
     * @return 更新入参
     */
    private static StyleUpdateReq updateReq(List<Long> goodsIds) {
        StyleUpdateReq req = new StyleUpdateReq();
        req.setCode(STYLE_CODE);
        req.setName("首页");
        req.setGoodsList(goodsList(goodsIds));
        return req;
    }

    /**
     * 铺货记录ID集合转为统一商品清单 (全部为普通商品)
     *
     * @param goodsIds 铺货记录ID集合, 可为空
     * @return 统一商品清单, 入参为空返回 null
     */
    private static List<StyleGoodsDTO> goodsList(List<Long> goodsIds) {
        if (goodsIds == null) {
            return null;
        }
        return goodsIds.stream().map(goodsId -> {
            StyleGoodsDTO item = new StyleGoodsDTO();
            item.setGoodsId(goodsId);
            return item;
        }).toList();
    }
}
