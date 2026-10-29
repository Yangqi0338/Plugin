package com.newzkl.platform.plugin.ruleTemplate.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.StoreApi;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StyleDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.enums.StoreStyleTemplateEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleTemplateQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleTemplateReq;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 样板店模板套用选品测试
 *
 * <p>锁定: 套用时按样式已保存的SPU集合复制铺货记录, 不再把铺货记录ID当SPU</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("样板店模板套用选品")
class StoreStyleTemplateDomainImplUseModelShopTest {

    /** 当前渠道商账号ID */
    private static final Long ACCOUNT_ID = 2001L;
    /** 样板店渠道商账号ID */
    private static final Long MODEL_SHOP_CHANNEL_ID = 3001L;
    /** 源样式编码 */
    private static final String SOURCE_STYLE_CODE = "ST-OLD";
    /** 新样式编码 */
    private static final String COPIED_STYLE_CODE = "ST-NEW";
    /** SPU ID */
    private static final Long SPU_ID = 9001L;

    @Mock
    private StoreStyleTemplateRepository templateRepository;

    @Mock
    private StyleRepository styleRepository;

    @Mock
    private StyleDomain styleDomain;

    @Mock
    private StoreApi storeApi;

    @Mock
    private LocalMessageApi localMessageApi;

    private StoreStyleTemplateDomainImpl templateDomain;

    @BeforeEach
    void setUp() {
        templateDomain = new StoreStyleTemplateDomainImpl(templateRepository, styleRepository, styleDomain,
                storeApi, localMessageApi);
        SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, String.valueOf(ACCOUNT_ID));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.remove();
    }

    @Test
    @DisplayName("套用样板模板: 按样式SPU集合同步铺货, 优先样板店渠道")
    void shouldSyncByStoredSpuIds() {
        mockCopyFlow(style(List.of(SPU_ID), List.of(11L)), 9999L, MODEL_SHOP_CHANNEL_ID);

        templateDomain.useModelShop(modelShopReq());

        verify(storeApi).syncStoreGoods(MODEL_SHOP_CHANNEL_ID, ACCOUNT_ID, List.of(SPU_ID));
    }

    @Test
    @DisplayName("套用样板模板: 历史样式无SPU集合时按样板店渠道兜底解析")
    void shouldResolveLegacySpuIds() {
        mockCopyFlow(style(null, List.of(11L)), 9999L, MODEL_SHOP_CHANNEL_ID);
        when(storeApi.spuIdsByGoodsIds(MODEL_SHOP_CHANNEL_ID, List.of(11L))).thenReturn(List.of(SPU_ID));

        templateDomain.useModelShop(modelShopReq());

        verify(storeApi).syncStoreGoods(MODEL_SHOP_CHANNEL_ID, ACCOUNT_ID, List.of(SPU_ID));
    }

    @Test
    @DisplayName("套用样板模板: 样板店渠道缺失时回退模板创建人")
    void shouldFallbackToCreatorChannel() {
        mockCopyFlow(style(List.of(SPU_ID), List.of(11L)), 4001L, null);

        templateDomain.useModelShop(modelShopReq());

        verify(storeApi).syncStoreGoods(4001L, ACCOUNT_ID, List.of(SPU_ID));
    }

    /**
     * 装配模板复制流程
     *
     * @param copiedStyle        复制后的样式
     * @param creatorId          源模板创建人
     * @param modelShopCreatorId 样板店渠道, 可为空
     */
    private void mockCopyFlow(StyleDTO copiedStyle, Long creatorId, Long modelShopCreatorId) {
        StoreStyleTemplateDTO source = new StoreStyleTemplateDTO();
        source.setCode("MODEL-TPL");
        source.setName("样板模板");
        source.setIsModelShop(com.newzkl.platform.base.common.core.model.enums.CommonEnum.YesOrNo.YES);
        source.setState(StoreStyleTemplateEnum.State.ENABLE);
        source.setStyleCode(SOURCE_STYLE_CODE);
        source.setStyleCodeList(List.of(SOURCE_STYLE_CODE));
        source.setCreatorId(creatorId);
        source.setModelShopCreatorId(modelShopCreatorId);
        when(templateRepository.detail(any(StoreStyleTemplateQuery.class))).thenReturn(source);
        when(templateRepository.save(any())).thenAnswer(invocation -> {
            StoreStyleTemplateDTO saved = invocation.getArgument(0);
            if (saved.getId() == null) {
                saved.setId(500L);
                saved.setCode("TPL-NEW");
            }
            return saved;
        });
        StyleDTO original = new StyleDTO();
        original.setTemplateCode(source.getCode());
        original.setCode(SOURCE_STYLE_CODE);
        Page<StyleDTO> stylePage = new Page<>();
        stylePage.setRecords(List.of(original));
        when(styleRepository.page(any())).thenReturn(stylePage);
        when(styleDomain.copy(any(), any())).thenReturn(copiedStyle);
        when(styleRepository.detail(eq(COPIED_STYLE_CODE))).thenReturn(copiedStyle);
    }

    /**
     * 构建套用样板模板入参
     *
     * @return 入参
     */
    private static StoreStyleTemplateReq modelShopReq() {
        StoreStyleTemplateReq req = new StoreStyleTemplateReq();
        req.setModelShopCode("MODEL-TPL");
        return req;
    }

    /**
     * 构建样式
     *
     * @param spuIds   已保存的SPU集合, 可为空
     * @param goodsIds 铺货记录ID集合
     * @return 样式
     */
    private static StyleDTO style(List<Long> spuIds, List<Long> goodsIds) {
        StyleDTO style = new StyleDTO();
        style.setCode(COPIED_STYLE_CODE);
        style.setSpuIdList(spuIds);
        style.setGoodsIdList(goodsIds);
        return style;
    }
}
