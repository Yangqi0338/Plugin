package com.newzkl.platform.plugin.ruleTemplate.application.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.common.core.model.req.CodeCommand;
import com.newzkl.platform.base.common.core.model.req.IdCommand;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.action.StoreStyleTemplateController;
import com.newzkl.platform.plugin.ruleTemplate.action.StyleController;
import com.newzkl.platform.plugin.ruleTemplate.application.service.StoreStyleTemplateService;
import com.newzkl.platform.base.common.ddd.action.config.json.JacksonConfig;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.*;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.*;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.*;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleTemplateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleTemplateQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleAppDetailRes;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StoreStyleAppContractTest {
    @Test void flagsUseSharedNumericEnumCodes() throws Exception {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JacksonConfig().enumDeserializeModule());
        assertEquals(CommonEnum.YesOrNo.YES, mapper.readValue("{\"isModelShop\":1}", StoreStyleTemplateQuery.class).getIsModelShop());
        assertEquals(CommonEnum.YesOrNo.NO, mapper.readValue("{\"isModelShop\":0}", StoreStyleTemplateQuery.class).getIsModelShop());
        assertNull(mapper.readValue("{\"isModelShop\":true}", StoreStyleTemplateQuery.class).getIsModelShop());
    }

    @Test void templateStatesUseSharedNumericEnumCodes() throws Exception {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JacksonConfig().enumDeserializeModule());
        for (StoreStyleEnum.TemplateState state : StoreStyleEnum.TemplateState.values()) {
            String json = "{\"state\":" + state.getCode() + "}";
            assertEquals(state, mapper.readValue(json, StoreStyleTemplateReq.class).getState());
            assertEquals(state, mapper.readValue(json, StoreStyleTemplateQuery.class).getState());
            assertEquals(state.getCode().toString(), mapper.writeValueAsString(state));
        }
    }

    @Test void appResponsePreservesHistoricalFieldsAndStringContent() throws Exception {
        StoreStyleAppDetailRes result = new StoreStyleAppDetailRes();
        result.setCreatorId(901L);
        result.setStyleContent("[]");
        com.fasterxml.jackson.databind.JsonNode json = new ObjectMapper().valueToTree(result);
        for (String key : java.util.List.of("id", "creatorId", "executor", "createTime", "updateTime", "styleCode",
                "styleName", "essentialColour", "auxiliaryColor", "packageDescribe", "isModelShop", "state",
                "client", "modelShopId", "modelShopName", "pageType", "styleContent", "goodsIdList",
                "pageRouteIdList", "pageStyleCodeList", "previewImage")) assertTrue(json.has(key), key);
        assertTrue(json.get("styleContent").isTextual());
        assertEquals(901L, json.get("creatorId").asLong());
    }
    @Test void userResolvesDefaultStoreAndPreservesCreatorAndJsonString() {
        assertAppLookup(AccountEnum.Client.USER);
    }

    @Test void channelResolvesOwnStoreWithoutUserDefaultLookup() {
        assertAppLookup(AccountEnum.Client.CHANNEL);
    }

    private void assertAppLookup(AccountEnum.Client client) {
        StyleDomain styles = mock(StyleDomain.class);
        StoreApi stores = mock(StoreApi.class);
        StoreStyleTemplateRepository templates = mock(StoreStyleTemplateRepository.class);
        StoreStyleTemplateServiceImpl service = new StoreStyleTemplateServiceImpl(styles, mock(StoreStyleTemplateDomain.class),
                mock(StyleRepository.class), templates, stores, mock(StyleGoodsApi.class));
        long storeId = client == AccountEnum.Client.USER ? 77L : 71L;
        if (client == AccountEnum.Client.USER) when(stores.defaultStoreId(71L)).thenReturn(77L);
        when(stores.storeById(storeId)).thenReturn(new StoreBinding(storeId, "home"));
        StyleDTO style = new StyleDTO();
        style.setTemplateId(301L);
        style.setCreatorId(901L);
        style.setStyleCode("home");
        style.setStyleContent("[{\"key\":\"goods\"}]");
        when(styles.getActiveStyle("home")).thenReturn(style);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getClient).thenReturn(client);
            StoreStyleAppDetailRes result = service.getModelShopStyle(71L);
            assertNotNull(result);
            assertEquals(901L, result.getCreatorId());
            assertEquals("[{\"key\":\"goods\"}]", result.getStyleContent());
            assertEquals(client, result.getClient());
        }
        verify(stores).storeById(storeId);
        if (client == AccountEnum.Client.CHANNEL) verify(stores, never()).defaultStoreId(anyLong());
    }

    @Test void useAcceptsSingleCodeAndCodeListJsonForms() throws Exception {
        StoreStyleTemplateService service = mock(StoreStyleTemplateService.class);
        StoreStyleTemplateController controller = new StoreStyleTemplateController(mock(StoreStyleTemplateDomain.class), service);
        ObjectMapper mapper = new ObjectMapper();
        controller.use(mapper.readValue("{\"code\":\"home\"}", CodeCommand.class));
        controller.use(mapper.readValue("{\"codeList\":[\"home\"]}", CodeCommand.class));
        verify(service, times(2)).use("home");
    }

    @Test void templateCommandsAndAppLookupsBelongToTemplateController() throws Exception {
        assertEquals("/store/styleTemplate",
                StoreStyleTemplateController.class.getAnnotation(RequestMapping.class).value()[0]);
        assertEquals("/style", StyleController.class.getAnnotation(RequestMapping.class).value()[0]);
        assertEquals("/copy", StoreStyleTemplateController.class.getMethod("copy", CodeCommand.class)
                .getAnnotation(PostMapping.class).value()[0]);
        assertEquals(java.util.List.of("/use"), Arrays.asList(StoreStyleTemplateController.class
                .getMethod("use", CodeCommand.class).getAnnotation(PostMapping.class).value()));
        assertEquals("/setDefault", StoreStyleTemplateController.class
                .getMethod("setDefault", IdCommand.class).getAnnotation(PostMapping.class).value()[0]);
        assertEquals("/list", StoreStyleTemplateController.class.getMethod("list", StoreStyleTemplateQuery.class)
                .getAnnotation(PostMapping.class).value()[0]);
        assertEquals("/getModelShopStyle", StoreStyleTemplateController.class.getMethod("getModelShopStyle")
                .getAnnotation(GetMapping.class).value()[0]);
        assertEquals("/setHomeStyle", StyleController.class.getMethod("setHomeStyle", CodeCommand.class)
                .getAnnotation(PostMapping.class).value()[0]);
        for (String name : java.util.List.of("copy", "use", "setDefaultStyle", "setDefaultTemplate", "list",
                "getModelShopStyle", "publish", "saveAndPublish")) {
            assertTrue(Arrays.stream(StyleController.class.getDeclaredMethods())
                    .noneMatch(method -> method.getName().equals(name)), name);
        }
    }
    @org.junit.jupiter.api.Test
    void storeSpiReadsOnlyPublishedStyle() {
        StyleDomain styles = mock(StyleDomain.class);
        StoreStyleSpiImpl spi = new StoreStyleSpiImpl(styles);
        assertNull(spi.selectByCode("inactive-home"));
        verify(styles).getActiveStyle("inactive-home");
        verify(styles, never()).getByStyleCode(anyString());
    }
}
