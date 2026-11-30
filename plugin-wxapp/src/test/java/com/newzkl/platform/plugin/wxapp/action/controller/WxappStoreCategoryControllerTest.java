package com.newzkl.platform.plugin.wxapp.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreCategoryDomain;
import com.newzkl.platform.base.biz.store.model.query.StoreCategoryQuery;
import com.newzkl.platform.base.biz.store.model.res.StoreCategoryRes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class WxappStoreCategoryControllerTest {

    @Mock
    private StoreCategoryDomain storeCategoryDomain;

    @Test
    void anonymousStoreCategoryPageUsesDefaultIndexSort() throws Exception {
        Object controller = newController();
        if (controller == null) {
            return;
        }
        StoreCategoryRes category = new StoreCategoryRes();
        category.setId(10L);
        category.setName("生鲜");
        Page<StoreCategoryRes> page = new Page<>();
        page.setRecords(List.of(category));
        when(storeCategoryDomain.queryPage(any())).thenReturn(page);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(post("/wxapi/storeCategory/queryPage")
                        .contentType("application/json")
                        .content("{\"name\":\"生鲜\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].name").value("生鲜"));

        ArgumentCaptor<StoreCategoryQuery> query = ArgumentCaptor.forClass(StoreCategoryQuery.class);
        verify(storeCategoryDomain).queryPage(query.capture());
        assertEquals("生鲜", query.getValue().getName());
        assertEquals(List.of("`index`"), query.getValue().getSortField());
    }

    private Object newController() {
        try {
            return Class.forName("com.newzkl.platform.plugin.wxapp.action.controller.WxappStoreCategoryController")
                    .getConstructor(StoreCategoryDomain.class).newInstance(storeCategoryDomain);
        } catch (ReflectiveOperationException exception) {
            fail("小程序门店分类 Controller 不存在或无法创建", exception);
            return null;
        }
    }
}
