package com.newzkl.platform.plugin.wxapp.action.controller;

import com.newzkl.platform.plugin.ruleTemplate.domain.service.StyleDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class WxappStyleControllerTest {

    @Mock
    private StyleDomain styleDomain;

    @Test
    void anonymousStyleDetailUsesStoreStyleCode() throws Exception {
        Object controller = newController();
        if (controller == null) {
            return;
        }
        StyleDTO style = new StyleDTO();
        style.setCode("ST-1");
        style.setName("默认样式");
        when(styleDomain.detail("ST-1")).thenReturn(style);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(get("/wxapi/style/getByStyleCode").param("storeStyleCode", "ST-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("ST-1"))
                .andExpect(jsonPath("$.data.name").value("默认样式"));
        verify(styleDomain).detail("ST-1");
    }

    private Object newController() {
        try {
            return Class.forName("com.newzkl.platform.plugin.wxapp.action.controller.WxappStyleController")
                    .getConstructor(StyleDomain.class).newInstance(styleDomain);
        } catch (ReflectiveOperationException exception) {
            fail("小程序样式详情 Controller 不存在或无法创建", exception);
            return null;
        }
    }
}
