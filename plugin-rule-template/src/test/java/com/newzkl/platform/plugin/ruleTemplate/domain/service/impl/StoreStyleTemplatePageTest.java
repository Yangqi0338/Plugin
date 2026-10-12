package com.newzkl.platform.plugin.ruleTemplate.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleTemplateQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleTemplateRes;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StoreStyleTemplatePageTest {

    @Test
    void pageReturnsBriefStylesWithoutChangingPaginationOrExposingStyleContent() {
        StoreStyleTemplateRepository templates = mock(StoreStyleTemplateRepository.class);
        StyleRepository styles = mock(StyleRepository.class);
        StoreStyleTemplateRes template = new StoreStyleTemplateRes();
        template.setId(10L);
        Page<StoreStyleTemplateRes> templatePage = new Page<>(2, 5, 12);
        templatePage.setRecords(List.of(template));
        when(templates.page(any())).thenReturn(templatePage);

        StyleDTO home = new StyleDTO();
        home.setId(20L);
        home.setStyleCode("home-code");
        home.setStyleName("首页甲");
        home.setPageType(StoreStyleEnum.PageType.HOME_PAGE);
        home.setStyleContent("private-content");
        home.setGoodsIdList(List.of(99L));
        StyleDTO another = new StyleDTO();
        another.setId(21L);
        another.setStyleCode("another-code");
        another.setStyleName("首页乙");
        another.setPageType(StoreStyleEnum.PageType.HOME_PAGE);
        Page<StyleDTO> stylePage = new Page<>();
        stylePage.setRecords(List.of(home, another));
        when(styles.page(any())).thenReturn(stylePage);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(7L);
            StoreStyleTemplateQuery query = new StoreStyleTemplateQuery();
            query.setCreatorId(88L);
            Page<StoreStyleTemplateRes> result = new StoreStyleTemplateDomainImpl(templates, styles).page(query);

            assertSame(templatePage, result);
            assertEquals(2, result.getCurrent());
            assertEquals(5, result.getSize());
            assertEquals(12, result.getTotal());
            assertEquals(7L, query.getCreatorId());
            assertEquals(2, template.getStyleList().size());
            assertEquals(20L, template.getStyleList().getFirst().getId());
            assertEquals("home-code", template.getStyleList().getFirst().getStyleCode());
            assertEquals("首页甲", template.getStyleList().getFirst().getName());
            assertEquals(StoreStyleEnum.PageType.HOME_PAGE, template.getStyleList().getFirst().getPageType());
            assertEquals("another-code", template.getStyleList().get(1).getStyleCode());
            verify(styles).page(argThat(styleQuery -> Long.valueOf(10L).equals(styleQuery.getTemplateId())));

            JsonNode json = new ObjectMapper().valueToTree(template);
            assertFalse(json.has("styles"));
            Set<String> fieldNames = new HashSet<>();
            json.path("styleList").get(0).fieldNames().forEachRemaining(fieldNames::add);
            assertEquals(Set.of("id", "styleCode", "name", "pageType"), fieldNames);
        }
    }

    @Test
    void emptyTemplateReturnsAnEmptyStyleList() {
        StoreStyleTemplateRepository templates = mock(StoreStyleTemplateRepository.class);
        StyleRepository styles = mock(StyleRepository.class);
        StoreStyleTemplateRes template = new StoreStyleTemplateRes();
        template.setId(10L);
        Page<StoreStyleTemplateRes> templatePage = new Page<>();
        templatePage.setRecords(List.of(template));
        when(templates.page(any())).thenReturn(templatePage);
        when(styles.page(any())).thenReturn(new Page<>());

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(7L);
            Page<StoreStyleTemplateRes> result = new StoreStyleTemplateDomainImpl(templates, styles)
                    .page(new StoreStyleTemplateQuery());

            assertTrue(result.getRecords().getFirst().getStyleList().isEmpty());
        }
    }
}
