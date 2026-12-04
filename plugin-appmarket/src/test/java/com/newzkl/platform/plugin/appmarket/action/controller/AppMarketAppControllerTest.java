package com.newzkl.platform.plugin.appmarket.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketAppDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppListDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 应用市场应用控制器测试
 *
 * @author noah
 */
@DisplayName("应用市场应用控制器")
@ExtendWith(MockitoExtension.class)
class AppMarketAppControllerTest {

    @Mock
    private AppMarketAppDomain appMarketAppDomain;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        AppMarketAppController controller = new AppMarketAppController(appMarketAppDomain);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    @DisplayName("创建应用委托领域服务")
    void create_delegates() throws Exception {
        when(appMarketAppDomain.create(eq(1), eq("应用A"), eq("活动说明"), isNull(), any(), any()))
                .thenReturn(1L);
        String body = "{\"appType\":1,\"name\":\"应用A\",\"description\":\"活动说明\","
                + "\"effectiveTime\":\"2026-12-01T00:00:00\",\"detailConfig\":{}}";

        mockMvc.perform(post("/appmarket/app/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(1));

        verify(appMarketAppDomain).create(eq(1), eq("应用A"), eq("活动说明"), isNull(), any(), any());
    }

    @Test
    @DisplayName("更新应用委托领域服务")
    void update_delegates() throws Exception {
        String body = "{\"id\":5,\"name\":\"应用A\",\"description\":\"活动说明\","
                + "\"effectiveTime\":\"2026-12-01T00:00:00\",\"detailConfig\":{}}";

        mockMvc.perform(post("/appmarket/app/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        verify(appMarketAppDomain).update(eq(5L), isNull(), eq("应用A"), eq("活动说明"), isNull(), any(), any());
    }

    @Test
    @DisplayName("分页委托领域服务")
    void page_delegates() throws Exception {
        AppMarketAppListDTO item = new AppMarketAppListDTO();
        item.setId(5L);
        item.setName("应用A");
        item.setDescription("活动说明");
        Page<AppMarketAppListDTO> page = new Page<>();
        page.setRecords(List.of(item));
        when(appMarketAppDomain.page(any())).thenReturn(page);

        mockMvc.perform(post("/appmarket/app/page")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].id").value(5))
                .andExpect(jsonPath("$.data.records[0].description").value("活动说明"))
                .andExpect(jsonPath("$.data.records[0].detailConfig").doesNotExist())
                .andExpect(jsonPath("$.data.records[0].baseConfig").doesNotExist());

        verify(appMarketAppDomain).page(any());
    }

    @Test
    @DisplayName("详情委托领域服务")
    void detail_delegates() throws Exception {
        AppMarketAppDTO app = new AppMarketAppDTO();
        app.setId(5L);
        app.setName("应用A");
        when(appMarketAppDomain.detail(5L)).thenReturn(app);

        mockMvc.perform(get("/appmarket/app/detail").param("id", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(5));

        verify(appMarketAppDomain).detail(5L);
    }

    @Test
    @DisplayName("旧活动端点不再映射")
    void oldActivityPath_notMapped() throws Exception {
        mockMvc.perform(post("/appmarket/activity/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound());
    }
}
