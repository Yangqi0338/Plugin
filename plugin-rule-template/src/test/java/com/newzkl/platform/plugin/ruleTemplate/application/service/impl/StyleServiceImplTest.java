package com.newzkl.platform.plugin.ruleTemplate.application.service.impl;

import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.*;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.*;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.*;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.*;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StyleReq;
import org.junit.jupiter.api.*;
import org.mockito.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StyleServiceImplTest {
    private final StyleDomain styles = mock(StyleDomain.class);
    private final StoreStyleTemplateDomain templates = mock(StoreStyleTemplateDomain.class);
    private final StyleRepository styleRepository = mock(StyleRepository.class);
    private final StoreStyleTemplateRepository templateRepository = mock(StoreStyleTemplateRepository.class);
    private final StoreApi stores = mock(StoreApi.class);
    private final StyleGoodsApi goods = mock(StyleGoodsApi.class);
    private final StoreStyleTemplateServiceImpl templateService = new StoreStyleTemplateServiceImpl(styles, templates, styleRepository, templateRepository, stores, goods);
    private final StyleServiceImpl service = new StyleServiceImpl(styles, templateService);
    private MockedStatic<SecurityUtils> security;
    private StyleDTO style;
    private StoreStyleTemplateDTO template;

    @BeforeEach void setup() {
        security = mockStatic(SecurityUtils.class);
        security.when(SecurityUtils::getAccountId).thenReturn(71L);
        style = new StyleDTO();
        style.setStyleCode("home-new");
        style.setTemplateId(301L);
        style.setCreatorId(71L);
        style.setPageType(StoreStyleEnum.PageType.HOME_PAGE);
        style.setState(StoreStyleEnum.State.ENABLE);
        template = new StoreStyleTemplateDTO();
        template.setId(301L);
        template.setStyleCode("home-new");
        template.setStyleCodeList(List.of("home-new"));
        template.setState(StoreStyleEnum.TemplateState.ENABLE);
        when(styles.detail("home-new")).thenReturn(style);
    }

    @AfterEach void close() { security.close(); }

    private StyleReq request(List<Long> ids) {
        StyleReq req = new StyleReq();
        req.setStyleCode("home-new");
        req.setGoodsIdList(ids);
        return req;
    }


    @Test void saveDeduplicatesFiltersExistingAndDeductsBeforeSelecting() {
        StyleReq req = request(Arrays.asList(11L, null, 11L, 12L));
        when(goods.filterNotDistributed(71L, List.of(11L, 12L))).thenReturn(List.of(12L));
        when(templates.detail(301L)).thenReturn(template);
        service.save(req);
        InOrder order = inOrder(goods, styles);
        order.verify(styles).updateByCode(req);
        order.verify(goods).lockSelection(71L);
        order.verify(goods).filterNotDistributed(71L, List.of(11L, 12L));
        order.verify(goods).subtractSeats(71L, 1, "home-new");
        order.verify(goods).selectGoods(71L, List.of(12L));
        verify(goods, never()).copyModelGoods(anyLong(), anyLong(), anyList());
    }

    @Test void modelGoodsComeFromSourceCreatorNotTemplateId() {
        template.setModelShopCreatorId(901L);
        template.setSourceTemplateId(801L);
        when(templates.detail(301L)).thenReturn(template);
        when(goods.filterNotDistributed(71L, List.of(11L))).thenReturn(List.of(11L), List.of());
        when(goods.filterNotDistributed(901L, List.of(11L))).thenReturn(List.of());
        service.save(request(List.of(11L)));
        InOrder order = inOrder(goods);
        order.verify(goods).filterNotDistributed(71L, List.of(11L));
        order.verify(goods).filterNotDistributed(901L, List.of(11L));
        order.verify(goods).subtractSeats(71L, 1, "home-new");
        order.verify(goods).copyModelGoods(901L, 71L, List.of(11L));
        order.verify(goods).filterNotDistributed(71L, List.of(11L));
        verify(goods, never()).selectGoods(anyLong(), anyList());
    }

    @Test void creationNeverSelectsGoods() {
        StyleReq req = request(List.of(11L));
        when(styles.create(req)).thenReturn(style);
        assertSame(style, service.create(req));
        verifyNoInteractions(goods, templates, stores);
    }

    @Test void copiedTemplateCanSelectNewGoodsMissingFromSource() {
        template.setModelShopCreatorId(901L);
        when(templates.detail(301L)).thenReturn(template);
        when(goods.filterNotDistributed(71L, List.of(11L, 12L))).thenReturn(List.of(11L, 12L));
        when(goods.filterNotDistributed(901L, List.of(11L, 12L))).thenReturn(List.of(12L));
        when(goods.filterNotDistributed(71L, List.of(11L))).thenReturn(List.of());
        service.save(request(List.of(11L, 12L)));
        verify(goods).subtractSeats(71L, 2, "home-new");
        verify(goods).copyModelGoods(901L, 71L, List.of(11L));
        verify(goods).selectGoods(71L, List.of(12L));
    }

    @Test void emptyGoodsDoNotDeductSeats() {
        service.save(request(List.of()));
        verifyNoInteractions(goods, templates, stores);
    }

    @Test void alreadyDistributedGoodsDoNotDeductSeats() {
        when(goods.filterNotDistributed(71L, List.of(11L))).thenReturn(List.of());
        service.save(request(List.of(11L)));
        verify(goods, never()).subtractSeats(anyLong(), anyInt(), anyString());
        verifyNoInteractions(templates, stores);
    }

}
