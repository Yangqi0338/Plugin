package com.newzkl.platform.plugin.wxapp.action.controller;

import com.newzkl.platform.base.biz.store.application.service.StoreService;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;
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

    @Mock
    private StoreService storeService;

    @Test
    void anonymousStoreDetailUsesRequestedStoreId() throws Exception {
        Object controller = newController();
        if (controller == null) {
            return;
        }
        StoreRes store = new StoreRes();
        store.setId(20L);
        store.setName("门店");
        when(storeService.store(20L)).thenReturn(store);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(post("/wxapi/store/store")
                        .contentType("application/json")
                        .content("{\"storeId\":20}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(20))
                .andExpect(jsonPath("$.data.name").value("门店"));
        verify(storeService).store(20L);
    }

    @Test
    void anonymousStoreDetailDoesNotFallbackToLoginAccount() throws Exception {
        Object controller = newController();
        if (controller == null) {
            return;
        }
        when(storeService.store(null)).thenReturn(new StoreRes());
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(post("/wxapi/store/store")
                        .contentType("application/json")
                        .content("{}"))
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
