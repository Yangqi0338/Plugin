package com.newzkl.platform.plugin.ruleTemplate.application.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.facade.model.StoreInfoRpcVO;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.StoreApi;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StoreStyleTemplateDomain;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StyleDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.enums.StoreStyleTemplateEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 样式发布选品测试
 *
 * <p>锁定: 发布时优先使用样式已保存的SPU集合; 历史样式(SPU集合为空)用模板源渠道商
 * 兜底解析铺货记录ID</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("样式发布选品")
class StoreStyleTemplateServiceImplPublishTest {

    /** 目标渠道商账号ID */
    private static final Long CHANNEL_ID = 2001L;
    /** 模板源渠道商账号ID */
    private static final Long SOURCE_CHANNEL_ID = 3001L;
    /** 模板编码 */
    private static final String TEMPLATE_CODE = "TPL-1";
    /** 样式编码 */
    private static final String STYLE_CODE = "ST-1";
    /** 门店主键 */
    private static final Long STORE_ID = 9001L;

    @Mock
    private StyleDomain styleDomain;

    @Mock
    private StoreStyleTemplateDomain templateDomain;

    @Mock
    private StyleRepository styleRepository;

    @Mock
    private StoreStyleTemplateRepository templateRepository;

    @Mock
    private StoreApi storeApi;

    @Mock
    private LocalMessageApi localMessageApi;

    private StoreStyleTemplateServiceImpl templateService;

    @BeforeEach
    void setUp() {
        templateService = new StoreStyleTemplateServiceImpl(styleDomain, templateDomain, styleRepository,
                templateRepository, storeApi, localMessageApi);
        SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, String.valueOf(CHANNEL_ID));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.remove();
    }

    @Test
    @DisplayName("发布: 优先使用样式已保存的SPU集合")
    void shouldPublishWithStoredSpuIds() {
        StyleDTO style = style(List.of(101L, 102L), List.of(11L, 12L));
        mockTemplate(style);

        templateService.use(TEMPLATE_CODE);

        verify(storeApi).shelfGoods(CHANNEL_ID, List.of(101L, 102L));
        verify(storeApi, never()).spuIdsByGoodsIds(any(), any());
    }

    @Test
    @DisplayName("发布: 历史样式无SPU集合时用模板源渠道商兜底解析")
    void shouldResolveLegacyStyleSpuIds() {
        StyleDTO style = style(null, List.of(11L, 12L));
        mockTemplate(style);
        when(storeApi.spuIdsByGoodsIds(SOURCE_CHANNEL_ID, List.of(11L, 12L))).thenReturn(List.of(101L));

        templateService.use(TEMPLATE_CODE);

        verify(storeApi).shelfGoods(CHANNEL_ID, List.of(101L));
    }

    /**
     * 装配发布所需的模板与样式
     *
     * @param style 首页样式
     */
    private void mockTemplate(StyleDTO style) {
        StoreStyleTemplateDTO template = new StoreStyleTemplateDTO();
        template.setCode(TEMPLATE_CODE);
        template.setName("模板");
        template.setState(StoreStyleTemplateEnum.State.ENABLE);
        template.setType(StoreStyleTemplateEnum.Type.NORMAL);
        template.setStyleCode(STYLE_CODE);
        template.setStyleCodeList(List.of(STYLE_CODE));
        // 创建人与样板店渠道不同, 用于验证兜底解析优先使用 modelShopCreatorId
        template.setCreatorId(9999L);
        template.setModelShopCreatorId(SOURCE_CHANNEL_ID);
        when(templateDomain.detail(TEMPLATE_CODE)).thenReturn(template);
        when(templateRepository.page(any())).thenReturn(new Page<>());
        when(styleRepository.page(any())).thenReturn(new Page<>());
        when(styleDomain.detail(STYLE_CODE)).thenReturn(style);
        when(styleRepository.detail(STYLE_CODE)).thenReturn(style);
        StoreInfoRpcVO store = new StoreInfoRpcVO();
        store.setId(STORE_ID);
        when(storeApi.storeByChannelId(CHANNEL_ID)).thenReturn(store);
    }

    /**
     * 构建首页样式
     *
     * @param spuIds 已保存的SPU集合, 可为空
     * @param goodsIds 铺货记录ID集合
     * @return 首页样式
     */
    private static StyleDTO style(List<Long> spuIds, List<Long> goodsIds) {
        StyleDTO style = new StyleDTO();
        style.setCode(STYLE_CODE);
        style.setPageType(StoreStyleEnum.PageType.HOME_PAGE);
        style.setState(StoreStyleEnum.State.ENABLE);
        style.setSpuIdList(spuIds);
        style.setGoodsIdList(goodsIds);
        return style;
    }
}
