package com.newzkl.platform.plugin.wxapp.action.controller;

import com.newzkl.platform.base.biz.store.application.service.StoreService;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;
import com.newzkl.platform.base.common.core.model.properties.SysProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class WxappStoreControllerTest {

    private final Long originalOfficialChannelId = SysProperties.officialChannelId;

    @Mock
    private StoreService storeService;

    @AfterEach
    void restoreOfficialChannelId() {
        SysProperties.officialChannelId = originalOfficialChannelId;
    }

    @Test
    void anonymousStoreDetailUsesOfficialChannelId() throws Exception {
        Object controller = newController();
        if (controller == null) {
            return;
        }
        SysProperties.officialChannelId = 20L;
        StoreRes store = new StoreRes();
        store.setId(20L);
        store.setName("门店");
        when(storeService.store(20L)).thenReturn(store);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(post("/wxapi/store/store"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(20))
                .andExpect(jsonPath("$.data.name").value("门店"));
        verify(storeService).store(20L);
    }

    @Test
    void anonymousStoreDetailPassesNullOfficialChannelId() throws Exception {
        Object controller = newController();
        if (controller == null) {
            return;
        }
        SysProperties.officialChannelId = null;
        when(storeService.store(null)).thenReturn(new StoreRes());
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(post("/wxapi/store/store"))
                .andExpect(status().isOk());
        verify(storeService).store(null);
    }

    private Object newController() {
        try {
            return Class.forName("com.newzkl.platform.plugin.wxapp.action.controller.WxappStoreController")
                    .getConstructor(StoreService.class).newInstance(storeService);
        } catch (ReflectiveOperationException exception) {
            fail("小程序门店 Controller 不存在或无法创建", exception);
            return null;
        }
    }
}
