package com.newzkl.platform.plugin.ruleTemplate.application.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.StoreApi;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.StoreBinding;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.StyleGoodsApi;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StyleDomain;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StoreStyleTemplateDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleTemplateQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleTemplateAppRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleAppDetailRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleTemplateRes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 门店样式模板命令与 APP 列表的业务边界回归
 */
class StoreStyleTemplateServiceImplTest {

    /**
     * 样式领域替身
     */
    private final StyleDomain styles = mock(StyleDomain.class);
    /**
     * 模板领域替身
     */
    private final StoreStyleTemplateDomain templates = mock(StoreStyleTemplateDomain.class);
    /**
     * 样式仓储替身
     */
    private final StyleRepository styleRepository = mock(StyleRepository.class);
    /**
     * 模板仓储替身
     */
    private final StoreStyleTemplateRepository templateRepository = mock(StoreStyleTemplateRepository.class);
    /**
     * 门店端口替身
     */
    private final StoreApi stores = mock(StoreApi.class);
    /**
     * 选品端口替身
     */
    private final StyleGoodsApi goods = mock(StyleGoodsApi.class);
    /**
     * 被测模板应用服务
     */
    private final StoreStyleTemplateServiceImpl service = new StoreStyleTemplateServiceImpl(
            styles, templates, styleRepository, templateRepository, stores, goods);
    /**
     * 当前账号上下文替身
     */
    private MockedStatic<SecurityUtils> security;
    /**
     * 模板当前绑定的首页
     */
    private StyleDTO home;
    /**
     * 当前账号的个人模板
     */
    private StoreStyleTemplateDTO template;

    @BeforeEach
    void setup() {
        security = mockStatic(SecurityUtils.class);
        security.when(SecurityUtils::getAccountId).thenReturn(71L);
        security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.ADMIN);
        home = new StyleDTO();
        home.setId(401L);
        home.setStyleCode("home-bound");
        home.setTemplateId(301L);
        home.setPageType(StoreStyleEnum.PageType.HOME_PAGE);
        home.setState(StoreStyleEnum.State.ENABLE);
        template = new StoreStyleTemplateDTO();
        template.setId(301L);
        template.setStyleCode("home-bound");
        template.setStyleCodeList(List.of("home-bound", "home-other"));
        template.setState(StoreStyleEnum.TemplateState.ENABLE);
        template.setIsModelShop(CommonEnum.YesOrNo.NO);
        when(styles.getByStyleCode("home-bound")).thenReturn(home);
        when(templates.detail(301L)).thenReturn(template);
    }

    @AfterEach
    void close() {
        security.close();
    }

    @Test
    void listForcesCurrentAccountPersonalTemplatesAndDisablesPagination() {
        security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.CHANNEL);
        StoreStyleTemplateQuery query = new StoreStyleTemplateQuery();
        query.setCreatorId(99L);
        query.setIsModelShop(CommonEnum.YesOrNo.YES);
        query.setPageNo(3);
        query.setPageSize(1);
        StoreStyleTemplateRes first = new StoreStyleTemplateRes();
        first.setId(301L);
        first.setModelShopName("my-template");
        first.setStyleCode("home-bound");
        StoreStyleTemplateRes second = new StoreStyleTemplateRes();
        second.setId(302L);
        second.setStyleCode("missing-home");
        Page<StoreStyleTemplateRes> page = new Page<>();
        page.setRecords(List.of(first, second));
        when(templateRepository.page(query)).thenReturn(page);
        home.setStyleContent("{\"title\":\"首页\"}");
        home.setGoodsIdList(List.of(11L, 12L));
        home.setPreviewImage("home-preview.png");
        home.setState(StoreStyleEnum.State.ACTIVE);
        when(styleRepository.detail("home-bound")).thenReturn(home);

        List<StoreStyleTemplateAppRes> result = service.list(query);

        assertEquals(71L, query.getCreatorId());
        assertEquals(CommonEnum.YesOrNo.NO, query.getIsModelShop());
        assertEquals(StoreStyleEnum.TemplateState.AUDITING, query.getStateNot());
        assertEquals(1, query.getPageNo());
        assertEquals(Integer.MAX_VALUE, query.getPageSize());
        assertEquals(2, result.size());
        assertEquals(301L, result.getFirst().getId());
        assertEquals("my-template", result.getFirst().getModelShopName());
        assertEquals("home-bound", result.getFirst().getStyleCode());
        assertEquals("{\"title\":\"首页\"}", result.getFirst().getStyleContent());
        assertEquals(List.of(11L, 12L), result.getFirst().getGoodsIdList());
        assertEquals("home-preview.png", result.getFirst().getPreviewImage());
        assertTrue(result.getFirst().isInUse());
        assertEquals(302L, result.get(1).getId());
        assertNull(result.get(1).getStyleContent());
        assertFalse(result.get(1).isInUse());
    }

    @Test
    void listNeverReadsHomeContentFromAnotherTemplate() {
        StoreStyleTemplateRes entry = new StoreStyleTemplateRes();
        entry.setId(302L);
        entry.setStyleCode("home-bound");
        Page<StoreStyleTemplateRes> page = new Page<>();
        page.setRecords(List.of(entry));
        when(templateRepository.page(any())).thenReturn(page);
        home.setStyleContent("private-content");
        home.setState(StoreStyleEnum.State.ACTIVE);
        when(styleRepository.detail("home-bound")).thenReturn(home);

        StoreStyleTemplateAppRes result = service.list(new StoreStyleTemplateQuery()).getFirst();

        assertNull(result.getStyleContent());
        assertNull(result.getGoodsIdList());
        assertFalse(result.isInUse());
    }

    @Test
    void emptyPersonalTemplateListReturnsEmptyCollection() {
        when(templateRepository.page(any())).thenReturn(new Page<>());

        assertTrue(service.list(new StoreStyleTemplateQuery()).isEmpty());

        verifyNoInteractions(styleRepository);
    }

    @Test
    void personalUsePublishesBoundHomeWithoutChangingTemplateBinding() {
        when(styles.getByStyleCode("home-bound")).thenReturn(home);
        when(templates.detail(301L)).thenReturn(template);
        when(stores.storeByChannelId(71L)).thenReturn(new StoreBinding(77L, null));

        service.use("home-bound");

        assertEquals(StoreStyleEnum.State.ACTIVE, home.getState());
        assertEquals("home-bound", template.getStyleCode());
        assertEquals(List.of("home-bound", "home-other"), template.getStyleCodeList());
        verify(stores).updateStyleCode(77L, "home-bound");
        verify(templates, never()).copy(anyLong());
        verify(styles, never()).setHomeStyle(anyString());
        verifyNoInteractions(templateRepository, goods);
    }

    @Test
    void useRejectsNonBoundHomeWithoutPublishingOrRebinding() {
        template.setStyleCode("home-other");

        assertThrows(PlatformException.class, () -> service.use("home-bound"));

        assertEquals("home-other", template.getStyleCode());
        verify(styles, never()).setHomeStyle(anyString());
        verifyNoInteractions(stores, goods, styleRepository, templateRepository);
    }

    @Test
    void appReadsPublishedStoreStyleWhenStoreAlreadyHasHomeCode() {
        security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.CHANNEL);
        when(stores.storeById(71L)).thenReturn(new StoreBinding(71L, "home-bound"));
        home.setState(StoreStyleEnum.State.ACTIVE);
        home.setStyleContent("{\"title\":\"published\"}");
        home.setCreatorId(71L);
        when(styles.getActiveStyle("home-bound")).thenReturn(home);
        when(templateRepository.detail(301L)).thenReturn(template);

        StoreStyleAppDetailRes result = service.getModelShopStyle(71L);

        assertEquals("home-bound", result.getStyleCode());
        assertEquals(StoreStyleEnum.State.ACTIVE, result.getState());
        assertEquals("{\"title\":\"published\"}", result.getStyleContent());
        assertEquals(71L, result.getCreatorId());
        assertEquals(List.of("home-other"), result.getPageStyleCodeList());
        verify(styles).getActiveStyle("home-bound");
        verify(templateRepository, never()).detail(any(StoreStyleTemplateQuery.class));
        verifyNoInteractions(styleRepository);
    }

    @Test
    void appWithoutPublishedCodeReadsEnabledHomeFromDefaultTemplate() {
        security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.CHANNEL);
        when(stores.storeById(71L)).thenReturn(new StoreBinding(71L, null));
        template.setState(StoreStyleEnum.TemplateState.DEFAULT);
        home.setStyleContent("{\"title\":\"default-template\"}");
        when(templateRepository.detail(any(StoreStyleTemplateQuery.class))).thenReturn(template);
        when(templateRepository.detail(301L)).thenReturn(template);
        when(styleRepository.detail("home-bound")).thenReturn(home);

        StoreStyleAppDetailRes result = service.getModelShopStyle(71L);

        assertEquals("home-bound", result.getStyleCode());
        assertEquals(StoreStyleEnum.State.ENABLE, result.getState());
        assertEquals("{\"title\":\"default-template\"}", result.getStyleContent());
        assertEquals(List.of("home-other"), result.getPageStyleCodeList());
        ArgumentCaptor<StoreStyleTemplateQuery> query = ArgumentCaptor.forClass(StoreStyleTemplateQuery.class);
        verify(templateRepository).detail(query.capture());
        assertEquals(StoreStyleEnum.TemplateState.DEFAULT, query.getValue().getState());
        verify(styles, never()).getActiveStyle(anyString());
    }

    @Test
    void appDefaultTemplateCannotExposeDisabledOrUnrelatedHome() {
        security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.CHANNEL);
        when(stores.storeById(71L)).thenReturn(new StoreBinding(71L, null));
        template.setState(StoreStyleEnum.TemplateState.DEFAULT);
        when(templateRepository.detail(any(StoreStyleTemplateQuery.class))).thenReturn(template);
        when(styleRepository.detail("home-bound")).thenReturn(home);
        home.setState(StoreStyleEnum.State.DISABLE);

        assertNull(service.getModelShopStyle(71L));

        home.setState(StoreStyleEnum.State.ENABLE);
        home.setTemplateId(999L);

        assertNull(service.getModelShopStyle(71L));
        verify(styles, never()).getActiveStyle(anyString());
    }

    @Test
    void appWithoutDefaultTemplateReturnsNoStyle() {
        security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.CHANNEL);
        when(stores.storeById(71L)).thenReturn(new StoreBinding(71L, null));

        assertNull(service.getModelShopStyle(71L));

        verifyNoInteractions(styleRepository);
        verify(styles, never()).getActiveStyle(anyString());
    }

    @Test
    void usingDefaultTemplateKeepsItsDefaultStateAndHomeBinding() {
        template.setState(StoreStyleEnum.TemplateState.DEFAULT);
        when(styles.getByStyleCode("home-bound")).thenReturn(home);
        when(templates.detail(301L)).thenReturn(template);
        when(stores.storeByChannelId(71L)).thenReturn(new StoreBinding(77L, null));

        service.use("home-bound");

        assertEquals(StoreStyleEnum.TemplateState.DEFAULT, template.getState());
        assertEquals("home-bound", template.getStyleCode());
        assertEquals(StoreStyleEnum.State.ACTIVE, home.getState());
        verify(stores).updateStyleCode(77L, "home-bound");
        verifyNoInteractions(templateRepository, goods);
    }
}
