package com.newzkl.platform.plugin.appmarket.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketRewardRuleTemplateDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateDTO;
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

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 奖励发放规则模板控制器测试
 *
 * @author noah
 */
@DisplayName("奖励发放规则模板控制器")
@ExtendWith(MockitoExtension.class)
class AppMarketRewardRuleTemplateControllerTest {

    @Mock
    private AppMarketRewardRuleTemplateDomain appMarketRewardRuleTemplateDomain;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        AppMarketRewardRuleTemplateController controller =
                new AppMarketRewardRuleTemplateController(appMarketRewardRuleTemplateDomain);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    @DisplayName("分页返回操作元信息")
    void page_returnsOperatorMetadata() throws Exception {
        Page<AppMarketRewardRuleTemplateDTO> page = new Page<>();
        page.setRecords(List.of(metadataTemplate()));
        when(appMarketRewardRuleTemplateDomain.page(any())).thenReturn(page);

        mockMvc.perform(post("/appmarket/reward-rule-template/page")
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
        when(appMarketRewardRuleTemplateDomain.detail(5L)).thenReturn(metadataTemplate());

        mockMvc.perform(get("/appmarket/reward-rule-template/detail").param("id", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.creatorId").value(100))
                .andExpect(jsonPath("$.data.createTime").exists())
                .andExpect(jsonPath("$.data.updateTime").exists())
                .andExpect(jsonPath("$.data.creatorName").value("张三"))
                .andExpect(jsonPath("$.data.updater").value(200))
                .andExpect(jsonPath("$.data.updaterName").value("李四"))
                .andExpect(jsonPath("$.data.executor").doesNotExist());
    }

    private AppMarketRewardRuleTemplateDTO metadataTemplate() {
        ExecutorDTO executor = new ExecutorDTO();
        executor.setCreatorName("张三");
        executor.setUpdater(200L);
        executor.setUpdaterName("李四");
        Map<String, Object> values = new HashMap<>();
        values.put("id", 5L);
        values.put("name", "模板A");
        values.put("creatorId", 100L);
        values.put("createTime", LocalDateTime.of(2026, 12, 1, 0, 0));
        values.put("updateTime", LocalDateTime.of(2026, 12, 2, 0, 0));
        values.put("executor", executor);
        return TransferUtils.transfer(values, AppMarketRewardRuleTemplateDTO::new);
    }
}
