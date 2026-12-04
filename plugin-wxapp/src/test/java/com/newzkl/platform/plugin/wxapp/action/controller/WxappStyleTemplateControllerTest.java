package com.newzkl.platform.plugin.wxapp.action.controller;

import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.plugin.ruleTemplate.application.service.StoreStyleTemplateService;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleAppDetailRes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class WxappStyleTemplateControllerTest {

    @Mock
    private StoreStyleTemplateService templateService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.remove();
    }

    @Test
    void styleUsesFrontendUserClientAndNullAccount() throws Exception {
        Object controller = newController();
        if (controller == null) {
            return;
        }
        StoreStyleAppDetailRes style = new StoreStyleAppDetailRes();
        style.setStyleCode("DEFAULT");
        SecurityContextHolder.set(TokenConstants.REQUEST_CLIENT, AccountEnum.Client.USER.getCode());
        when(templateService.getStyle(null, null)).thenAnswer(invocation -> {
            assertEquals(AccountEnum.Client.USER, SecurityUtils.getClient());
            return style;
        });
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(get("/wxapi/store/styleTemplate/getStyle"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.styleCode").value("DEFAULT"));
        verify(templateService).getStyle(null, null);
    }

    private Object newController() {
        try {
            return Class.forName("com.newzkl.platform.plugin.wxapp.action.controller.WxappStyleTemplateController")
                    .getConstructor(StoreStyleTemplateService.class).newInstance(templateService);
        } catch (ReflectiveOperationException exception) {
            fail("小程序样式 Controller 不存在或无法创建", exception);
            return null;
        }
    }
}
