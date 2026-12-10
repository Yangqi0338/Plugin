package com.newzkl.platform.plugin.appmarket.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketAppDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppListDTO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketStorePageQuery;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketStoreRes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
    @DisplayName("分页返回操作元信息")
    void page_returnsOperatorMetadata() throws Exception {
        Page<AppMarketAppListDTO> page = new Page<>();
        page.setRecords(List.of(metadataItem()));
        when(appMarketAppDomain.page(any())).thenReturn(page);

        mockMvc.perform(post("/appmarket/app/page")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].creatorId").value(100))
                .andExpect(jsonPath("$.data.records[0].createTime").exists())
                .andExpect(jsonPath("$.data.records[0].updateTime").exists())
                .andExpect(jsonPath("$.data.records[0].creatorName").value("张三"))
                .andExpect(jsonPath("$.data.records[0].updater").value(200))
                .andExpect(jsonPath("$.data.records[0].updaterName").value("李四"))
                .andExpect(jsonPath("$.data.records[0].executor").doesNotExist());
    }

    @Test
    @DisplayName("详情返回操作元信息")
    void detail_returnsOperatorMetadata() throws Exception {
        Map<String, Object> values = metadataValues();
        AppMarketAppDTO app = TransferUtils.transfer(values, AppMarketAppDTO::new);
        when(appMarketAppDomain.detail(5L)).thenReturn(app);

        mockMvc.perform(get("/appmarket/app/detail").param("id", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.creatorId").value(100))
                .andExpect(jsonPath("$.data.createTime").exists())
                .andExpect(jsonPath("$.data.updateTime").exists())
                .andExpect(jsonPath("$.data.creatorName").value("张三"))
                .andExpect(jsonPath("$.data.updater").value(200))
                .andExpect(jsonPath("$.data.updaterName").value("李四"))
                .andExpect(jsonPath("$.data.executor").doesNotExist());
    }

    private AppMarketAppListDTO metadataItem() {
        return TransferUtils.transfer(metadataValues(), AppMarketAppListDTO::new);
    }

    private Map<String, Object> metadataValues() {
        ExecutorDTO executor = new ExecutorDTO();
        executor.setCreatorName("张三");
        executor.setUpdater(200L);
        executor.setUpdaterName("李四");
        Map<String, Object> values = new HashMap<>();
        values.put("id", 5L);
        values.put("name", "应用A");
        values.put("description", "活动说明");
        values.put("creatorId", 100L);
        values.put("createTime", LocalDateTime.of(2026, 12, 1, 0, 0));
        values.put("updateTime", LocalDateTime.of(2026, 12, 2, 0, 0));
        values.put("executor", executor);
        return values;
    }

    @Test
    @DisplayName("门店分页委托领域服务")
    void storePage_delegates() throws Exception {
        AppMarketStoreRes row = new AppMarketStoreRes();
        row.setId(3L);
        row.setName("门店A");
        row.setChannelId(10L);
        row.setLogo("https://x/logo.png");
        Page<AppMarketStoreRes> page = new Page<>();
        page.setRecords(List.of(row));
        when(appMarketAppDomain.pageStores(any())).thenReturn(page);

        mockMvc.perform(post("/appmarket/app/storePage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"门店\",\"pageNo\":1,\"pageSize\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].id").value(3))
                .andExpect(jsonPath("$.data.records[0].name").value("门店A"))
                .andExpect(jsonPath("$.data.records[0].channelId").value(10))
                .andExpect(jsonPath("$.data.records[0].logo").value("https://x/logo.png"));

        ArgumentCaptor<AppMarketStorePageQuery> captor = ArgumentCaptor.forClass(AppMarketStorePageQuery.class);
        verify(appMarketAppDomain).pageStores(captor.capture());
        assertEquals("门店", captor.getValue().getName());
        assertEquals(1, captor.getValue().getPageNo());
        assertEquals(10, captor.getValue().getPageSize());
    }

    @Test
    @DisplayName("门店分页权限: 平台端与脉脉通渠道商端")
    void storePage_permission() throws Exception {
        FuncPermission permission = AppMarketAppController.class
                .getMethod("storePage", AppMarketStorePageQuery.class)
                .getAnnotation(FuncPermission.class);
        assertNotNull(permission);
        List<AccountEnum.Client> clients = Arrays.asList(permission.client());
        assertTrue(clients.containsAll(
                List.of(AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL)));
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
