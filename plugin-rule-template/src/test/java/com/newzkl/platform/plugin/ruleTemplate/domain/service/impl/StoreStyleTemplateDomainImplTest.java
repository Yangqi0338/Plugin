package com.newzkl.platform.plugin.ruleTemplate.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleTemplateQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.ApplyModelShopReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.AuditModelShopReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleTemplateReq;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class StoreStyleTemplateDomainImplTest {
    @Test void privateQueryAlwaysUsesCurrentCreatorRatherThanRequestedCreator() {
        StoreStyleTemplateRepository templates = mock(StoreStyleTemplateRepository.class); StyleRepository styles = mock(StyleRepository.class);
        when(templates.page(any())).thenReturn(new Page<>());
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(7L);
            StoreStyleTemplateQuery query = new StoreStyleTemplateQuery(); query.setCreatorId(99L);
            new StoreStyleTemplateDomainImpl(templates, styles).page(query);
            assertEquals(7L, query.getCreatorId()); assertEquals(CommonEnum.YesOrNo.NO, query.getIsModelShop());
            assertEquals(StoreStyleEnum.TemplateState.AUDITING, query.getStateNot());
        }
    }

    @Test void auditUpdatesSnapshotWithoutCreatingAnotherStyle() {
        StoreStyleTemplateRepository templates = mock(StoreStyleTemplateRepository.class); StyleRepository styles = mock(StyleRepository.class);
        StoreStyleTemplateDTO snapshot = new StoreStyleTemplateDTO(); snapshot.setId(2L); snapshot.setIsModelShop(CommonEnum.YesOrNo.YES); snapshot.setAuditState(AuditEnum.State.AUDITING); snapshot.setState(StoreStyleEnum.TemplateState.AUDITING);
        when(templates.detail(2L)).thenReturn(snapshot);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.ADMIN);
            AuditModelShopReq req = new AuditModelShopReq(); req.setId(2L); req.setAuditState(AuditEnum.State.SUCCESS);
            new StoreStyleTemplateDomainImpl(templates, styles).auditModelShop(req);
            assertEquals(AuditEnum.State.SUCCESS, snapshot.getAuditState()); assertEquals(StoreStyleEnum.TemplateState.ENABLE, snapshot.getState()); verifyNoInteractions(styles);
        }
    }

    @Test void publicModelQueryOnlyReturnsApprovedEnabledModelsToOrdinaryUsers() {
        StoreStyleTemplateRepository templates = mock(StoreStyleTemplateRepository.class); StyleRepository styles = mock(StyleRepository.class);
        when(templates.page(any())).thenReturn(new Page<>());
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.USER);
            StoreStyleTemplateQuery query = new StoreStyleTemplateQuery(); query.setIsModelShop(CommonEnum.YesOrNo.YES); query.setAuditState(AuditEnum.State.AUDITING);
            new StoreStyleTemplateDomainImpl(templates, styles).page(query);
            assertEquals(AuditEnum.State.SUCCESS, query.getAuditState()); assertEquals(List.of(StoreStyleEnum.TemplateState.ENABLE, StoreStyleEnum.TemplateState.DEFAULT), query.getStateList());
            assertEquals(StoreStyleEnum.TemplateState.AUDITING, query.getStateNot());
        }
    }

    @Test void incompleteTemplateCannotBeCopied() {
        StoreStyleTemplateRepository templates = mock(StoreStyleTemplateRepository.class); StyleRepository styles = mock(StyleRepository.class);
        StoreStyleTemplateDTO source = new StoreStyleTemplateDTO(); source.setId(1L); source.setCreatorId(7L); source.setIsModelShop(CommonEnum.YesOrNo.NO);
        source.setStyleCode("missing"); source.setStyleCodeList(List.of("a")); when(templates.detail(1L)).thenReturn(source);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(7L);
            ApplyModelShopReq req = new ApplyModelShopReq(); req.setTemplateId(1L);
            assertThrows(RuntimeException.class, () -> new StoreStyleTemplateDomainImpl(templates, styles).applyModelShop(req));
            verify(templates, never()).save(any()); verifyNoInteractions(styles);
        }
    }

    @Test void emptyCreationBindsHomepageToNewTemplate() {
        StoreStyleTemplateRepository templates = mock(StoreStyleTemplateRepository.class);
        StyleRepository styles = mock(StyleRepository.class);
        when(templates.save(any())).thenAnswer(call -> {
            StoreStyleTemplateDTO dto = call.getArgument(0);
            if (dto.getId() == null) {
                assertNull(dto.getCreatorId());
                dto.setId(10L);
                dto.setCreatorId(7L);
            }
            return dto;
        });
        when(styles.create(any())).thenAnswer(call -> {
            StyleDTO dto = call.getArgument(0);
            assertNull(dto.getCreatorId());
            dto.setCreatorId(7L);
            dto.setStyleCode("new-home");
            return dto;
        });
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(7L);
            StoreStyleTemplateDTO result = new StoreStyleTemplateDomainImpl(templates, styles).create(new StoreStyleTemplateReq());
            assertEquals(CommonEnum.YesOrNo.NO, result.getIsModelShop());
            assertEquals(StoreStyleEnum.TemplateState.ENABLE, result.getState());
            assertEquals(7L, result.getCreatorId());
            assertEquals("new-home", result.getStyleCode());
            assertEquals(List.of("new-home"), result.getStyleCodeList());
            verify(styles).create(argThat(style -> style.getTemplateId().equals(10L) && style.getPageType() == StoreStyleEnum.PageType.HOME_PAGE));
        }
    }

    @Test void applyingCopiesAllStylesAndRemapsHomepageWithoutMutatingSource() {
        StoreStyleTemplateRepository templates = mock(StoreStyleTemplateRepository.class);
        StyleRepository styles = mock(StyleRepository.class);
        StoreStyleTemplateDTO source = new StoreStyleTemplateDTO(); source.setId(1L); source.setCreatorId(7L);
        source.setIsModelShop(CommonEnum.YesOrNo.NO); source.setStyleCode("a"); source.setStyleCodeList(new ArrayList<>(List.of("a", "b")));
        when(templates.detail(1L)).thenReturn(source);
        when(templates.save(any())).thenAnswer(call -> {
            StoreStyleTemplateDTO dto = call.getArgument(0);
            if (dto.getId() == null) {
                assertNull(dto.getCreatorId());
                assertEquals(7L, dto.getModelShopCreatorId());
                dto.setId(2L);
                dto.setCreatorId(7L);
            }
            return dto;
        });
        StyleDTO home = new StyleDTO(); home.setStyleCode("a"); home.setTemplateId(1L); home.setCreatorId(7L); home.setPageType(StoreStyleEnum.PageType.HOME_PAGE); home.setGoodsIdList(new ArrayList<>(List.of(9L)));
        StyleDTO second = new StyleDTO(); second.setStyleCode("b"); second.setTemplateId(1L); second.setCreatorId(7L); second.setPageType(StoreStyleEnum.PageType.HOME_PAGE);
        Page<StyleDTO> page = new Page<StyleDTO>(); page.setRecords(List.of(home, second)); when(styles.page(any())).thenReturn(page);
        List<StyleDTO> copies = new ArrayList<StyleDTO>();
        when(styles.create(any())).thenAnswer(call -> {
            StyleDTO dto = call.getArgument(0);
            assertNull(dto.getCreatorId());
            dto.setCreatorId(7L);
            dto.setStyleCode("new-" + copies.size());
            copies.add(dto);
            return dto;
        });
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(7L);
            ApplyModelShopReq req = new ApplyModelShopReq(); req.setTemplateId(1L);
            StoreStyleTemplateDTO result = new StoreStyleTemplateDomainImpl(templates, styles).applyModelShop(req);
            assertEquals(CommonEnum.YesOrNo.YES, result.getIsModelShop()); assertEquals(AuditEnum.State.AUDITING, result.getAuditState());
            assertEquals(StoreStyleEnum.TemplateState.AUDITING, result.getState());
            assertEquals(7L, result.getCreatorId());
            assertEquals(7L, result.getModelShopCreatorId());
            assertEquals(2, result.getStyleCodeList().size()); assertTrue(result.getStyleCodeList().contains(result.getStyleCode()));
            assertFalse(result.getStyleCodeList().contains("a")); assertEquals(List.of("a", "b"), source.getStyleCodeList()); assertEquals(1L, home.getTemplateId());
            assertEquals(List.of("new-0", "new-1"), result.getStyleCodeList()); assertEquals("new-0", result.getStyleCode());
            assertTrue(copies.stream().allMatch(style -> style.getTemplateId().equals(2L) && style.getState() == StoreStyleEnum.State.ENABLE));
            assertTrue(copies.stream().allMatch(style -> Objects.equals(7L, style.getCreatorId())));
            copies.getFirst().getGoodsIdList().add(10L); assertEquals(List.of(9L), home.getGoodsIdList());
        }
    }

    @Test
    void ordinaryPrivateQueryCannotExposeAuditingTemplatesEvenWithExplicitRequest() {
        StoreStyleTemplateRepository templates = mock(StoreStyleTemplateRepository.class);
        StyleRepository styles = mock(StyleRepository.class);
        when(templates.page(any())).thenReturn(new Page<>());
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(7L);
            security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.USER);
            StoreStyleTemplateQuery query = new StoreStyleTemplateQuery();
            query.setState(StoreStyleEnum.TemplateState.AUDITING);
            query.setStateNot(StoreStyleEnum.TemplateState.DISABLE);

            new StoreStyleTemplateDomainImpl(templates, styles).page(query);

            assertEquals(7L, query.getCreatorId());
            assertEquals(StoreStyleEnum.TemplateState.AUDITING, query.getStateNot());
            verify(templates).page(query);
        }
    }

    @Test
    void rejectingModelSnapshotDisablesItWithoutCreatingStyles() {
        StoreStyleTemplateRepository templates = mock(StoreStyleTemplateRepository.class);
        StyleRepository styles = mock(StyleRepository.class);
        StoreStyleTemplateDTO snapshot = new StoreStyleTemplateDTO();
        snapshot.setId(2L);
        snapshot.setIsModelShop(CommonEnum.YesOrNo.YES);
        snapshot.setAuditState(AuditEnum.State.AUDITING);
        snapshot.setState(StoreStyleEnum.TemplateState.AUDITING);
        when(templates.detail(2L)).thenReturn(snapshot);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.ADMIN);
            AuditModelShopReq req = new AuditModelShopReq();
            req.setId(2L);
            req.setAuditState(AuditEnum.State.FAIL);

            new StoreStyleTemplateDomainImpl(templates, styles).auditModelShop(req);

            assertEquals(AuditEnum.State.FAIL, snapshot.getAuditState());
            assertEquals(StoreStyleEnum.TemplateState.DISABLE, snapshot.getState());
            verify(templates).save(snapshot);
            verifyNoInteractions(styles);
        }
    }

    @Test
    void updateCannotAssignDefaultOrAuditingState() {
        StoreStyleTemplateRepository templates = mock(StoreStyleTemplateRepository.class);
        StyleRepository styles = mock(StyleRepository.class);
        StoreStyleTemplateDTO template = new StoreStyleTemplateDTO();
        template.setId(1L);
        template.setCreatorId(7L);
        template.setIsModelShop(CommonEnum.YesOrNo.NO);
        template.setState(StoreStyleEnum.TemplateState.ENABLE);
        when(templates.detail(1L)).thenReturn(template);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(7L);
            StoreStyleTemplateDomainImpl domain = new StoreStyleTemplateDomainImpl(templates, styles);
            for (StoreStyleEnum.TemplateState state : List.of(StoreStyleEnum.TemplateState.DEFAULT,
                    StoreStyleEnum.TemplateState.AUDITING)) {
                StoreStyleTemplateReq req = new StoreStyleTemplateReq();
                req.setId(1L);
                req.setState(state);

                assertThrows(RuntimeException.class, () -> domain.update(req));
            }
            assertEquals(StoreStyleEnum.TemplateState.ENABLE, template.getState());
            verify(templates, never()).save(any());
        }
    }

    @Test
    void copyingApprovedDefaultModelCreatesAnEnabledPersonalTemplate() {
        StoreStyleTemplateRepository templates = mock(StoreStyleTemplateRepository.class);
        StyleRepository styles = mock(StyleRepository.class);
        StoreStyleTemplateDTO source = new StoreStyleTemplateDTO();
        source.setId(1L);
        source.setCreatorId(8L);
        source.setIsModelShop(CommonEnum.YesOrNo.YES);
        source.setState(StoreStyleEnum.TemplateState.DEFAULT);
        source.setAuditState(AuditEnum.State.SUCCESS);
        source.setStyleCode("source-home");
        source.setStyleCodeList(List.of("source-home"));
        when(templates.detail(1L)).thenReturn(source);
        StyleDTO home = new StyleDTO();
        home.setTemplateId(1L);
        home.setStyleCode("source-home");
        home.setPageType(StoreStyleEnum.PageType.HOME_PAGE);
        Page<StyleDTO> sourceStyles = new Page<>();
        sourceStyles.setRecords(List.of(home));
        when(styles.page(any())).thenReturn(sourceStyles);
        when(templates.save(any())).thenAnswer(call -> {
            StoreStyleTemplateDTO template = call.getArgument(0);
            if (template.getId() == null) {
                template.setId(2L);
            }
            return template;
        });
        when(styles.create(any())).thenAnswer(call -> {
            StyleDTO style = call.getArgument(0);
            style.setStyleCode("copied-home");
            return style;
        });
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(7L);

            StoreStyleTemplateDTO copy = new StoreStyleTemplateDomainImpl(templates, styles).copy(1L);

            assertEquals(StoreStyleEnum.TemplateState.ENABLE, copy.getState());
            assertEquals(CommonEnum.YesOrNo.NO, copy.getIsModelShop());
            assertNull(copy.getAuditState());
            assertEquals("copied-home", copy.getStyleCode());
            assertEquals(List.of("copied-home"), copy.getStyleCodeList());
            assertEquals(StoreStyleEnum.TemplateState.DEFAULT, source.getState());
            verify(templates).incrementNum(1L, 1, 0);
        }
    }

    @Test
    void updateCannotBypassPendingModelAudit() {
        StoreStyleTemplateRepository templates = mock(StoreStyleTemplateRepository.class);
        StyleRepository styles = mock(StyleRepository.class);
        StoreStyleTemplateDTO template = new StoreStyleTemplateDTO();
        template.setId(2L);
        template.setIsModelShop(CommonEnum.YesOrNo.YES);
        template.setState(StoreStyleEnum.TemplateState.AUDITING);
        template.setAuditState(AuditEnum.State.AUDITING);
        when(templates.detail(2L)).thenReturn(template);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.ADMIN);
            StoreStyleTemplateReq req = new StoreStyleTemplateReq();
            req.setId(2L);
            req.setState(StoreStyleEnum.TemplateState.ENABLE);

            assertThrows(RuntimeException.class,
                    () -> new StoreStyleTemplateDomainImpl(templates, styles).update(req));

            assertEquals(StoreStyleEnum.TemplateState.AUDITING, template.getState());
            verify(templates, never()).save(any());
        }
    }
}
