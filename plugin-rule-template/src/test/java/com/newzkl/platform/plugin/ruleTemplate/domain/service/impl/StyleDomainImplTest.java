package com.newzkl.platform.plugin.ruleTemplate.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StyleReq;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class StyleDomainImplTest {
    private final StyleRepository styles = mock(StyleRepository.class);
    private final StoreStyleTemplateRepository templates = mock(StoreStyleTemplateRepository.class);
    private final StyleDomainImpl domain = new StyleDomainImpl(styles, templates);

    private StoreStyleTemplateDTO template() {
        StoreStyleTemplateDTO template = new StoreStyleTemplateDTO();
        template.setId(1L); template.setCreatorId(7L); template.setIsModelShop(CommonEnum.YesOrNo.NO);
        template.setStyleCode("old"); template.setStyleCodeList(List.of("old", "new"));
        when(templates.detail(1L)).thenReturn(template);
        return template;
    }

    private StyleDTO style(String code) {
        StyleDTO style = new StyleDTO(); style.setTemplateId(1L); style.setCreatorId(7L);
        style.setStyleCode(code); style.setPageType(StoreStyleEnum.PageType.HOME_PAGE);
        style.setState(StoreStyleEnum.State.ENABLE); when(styles.detail(code)).thenReturn(style);
        return style;
    }

    @Test
    void creatingStyleReturnsPersistenceCreatorAndBindsGeneratedCode() {
        StoreStyleTemplateDTO template = template();
        when(styles.create(any())).thenAnswer(call -> {
            StyleDTO dto = call.getArgument(0);
            assertNull(dto.getCreatorId());
            assertNull(dto.getId());
            assertNull(dto.getStyleCode());
            dto.setId(3L);
            dto.setCreatorId(7L);
            dto.setStyleCode("generated-style");
            return dto;
        });
        StyleReq req = new StyleReq();
        req.setTemplateId(1L);
        req.setPageType(StoreStyleEnum.PageType.HOME_PAGE);
        try (org.mockito.MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(7L);
            StyleDTO created = domain.create(req);
            assertEquals(7L, created.getCreatorId());
            assertEquals(3L, created.getId());
            assertEquals(List.of("old", "new", "generated-style"), template.getStyleCodeList());
            verify(templates).save(template);
        }
    }

    @Test void switchingDefaultOnlyUpdatesThisTemplateAndDisablesOldActiveHome() {
        StoreStyleTemplateDTO template = template(); StyleDTO old = style("old"); old.setState(StoreStyleEnum.State.ACTIVE);
        StyleDTO next = style("new");
        try (org.mockito.MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(7L);
            domain.setHomeStyle("new");
            assertEquals("new", template.getStyleCode());
            assertEquals(StoreStyleEnum.State.ENABLE, old.getState());
            assertEquals(StoreStyleEnum.State.ENABLE, next.getState());
            verify(styles).update(old); verify(templates).save(template);
        }
    }

    @Test void boundHomepageCannotBeDeleted() {
        template(); style("old");
        try (org.mockito.MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(7L);
            assertThrows(RuntimeException.class, () -> domain.delete("old"));
            verify(styles, never()).delete(any());
        }
    }

    @Test void ordinarySaveCannotPublishDraftAndKeepsExistingActiveState() {
        template(); StyleDTO style = style("new");
        StyleReq req = new StyleReq(); req.setStyleCode("new"); req.setState(StoreStyleEnum.State.ACTIVE);
        try (org.mockito.MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(7L);
            assertThrows(RuntimeException.class, () -> domain.updateByCode(req));
            verify(styles, never()).update(any());
            style.setState(StoreStyleEnum.State.ACTIVE); req.setState(null);
            domain.updateByCode(req);
            verify(styles).update(argThat(dto -> dto.getState() == StoreStyleEnum.State.ACTIVE));
            req.setState(StoreStyleEnum.State.DISABLE);
            domain.updateByCode(req);
            verify(styles).update(argThat(dto -> dto.getState() == StoreStyleEnum.State.DISABLE));
        }
    }

    @Test void anonymousQueriesCannotExposePrivateStyles() {
        try (org.mockito.MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(null);
            assertThrows(RuntimeException.class, () -> domain.page(new com.newzkl.platform.plugin.ruleTemplate.model.query.StyleQuery()));
            verifyNoInteractions(styles, templates);
        }
    }

    @Test void miniappReadsOnlyActiveCode() {
        Page<StyleDTO> page = new Page<StyleDTO>(); page.setRecords(List.of(new StyleDTO()));
        when(styles.page(any())).thenReturn(page);
        assertNotNull(domain.getActiveStyle("published"));
        verify(styles).page(argThat(query -> query.getState() == StoreStyleEnum.State.ACTIVE
                && query.getStyleCodeList().equals(List.of("published"))));
    }

    @Test void emptyActiveCodeReturnsNullWithoutQueryingRepository() {
        assertNull(domain.getActiveStyle(null));
        assertNull(domain.getActiveStyle(""));
        assertNull(domain.getActiveStyle("   "));
        verifyNoInteractions(styles, templates);
    }

    @Test void deletingSecondaryStyleMaintainsTemplateListWithoutMutatingOriginalList() {
        StoreStyleTemplateDTO template = template(); style("new"); when(styles.delete(any())).thenReturn(1);
        List<String> original = template.getStyleCodeList();
        try (org.mockito.MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(7L);
            domain.delete("new");
            assertEquals(List.of("old"), template.getStyleCodeList());
            assertEquals(List.of("old", "new"), original);
            verify(templates).save(template);
        }
    }
}
