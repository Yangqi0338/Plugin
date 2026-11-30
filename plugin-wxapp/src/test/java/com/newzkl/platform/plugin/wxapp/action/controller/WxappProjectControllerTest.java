package com.newzkl.platform.plugin.wxapp.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.service.ProjectDomain;
import com.newzkl.platform.base.biz.content.model.query.ProjectQuery;
import com.newzkl.platform.base.biz.content.model.res.ProjectRes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class WxappProjectControllerTest {

    @Mock
    private ProjectDomain projectDomain;

    @Test
    void anonymousProjectPageDoesNotInjectLoginAccount() throws Exception {
        Object controller = newController();
        if (controller == null) {
            return;
        }
        ProjectRes project = new ProjectRes();
        project.setId(10L);
        Page<ProjectRes> page = new Page<>();
        page.setRecords(List.of(project));
        when(projectDomain.queryPage(any())).thenReturn(page);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(post("/wxapi/project/queryPage")
                        .contentType("application/json")
                        .content("{\"name\":\"项目\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].id").value(10));

        ArgumentCaptor<ProjectQuery> query = ArgumentCaptor.forClass(ProjectQuery.class);
        verify(projectDomain).queryPage(query.capture());
        assertEquals("项目", query.getValue().getName());
        assertNull(query.getValue().getAccountId());
    }

    @Test
    void anonymousProjectDetailUsesPathId() throws Exception {
        Object controller = newController();
        if (controller == null) {
            return;
        }
        ProjectRes project = new ProjectRes();
        project.setId(10L);
        when(projectDomain.detail(10L)).thenReturn(project);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/wxapi/project/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(10));
        verify(projectDomain).detail(10L);
    }

    private Object newController() {
        try {
            return Class.forName("com.newzkl.platform.plugin.wxapp.action.controller.WxappProjectController")
                    .getConstructor(ProjectDomain.class).newInstance(projectDomain);
        } catch (ReflectiveOperationException exception) {
            fail("小程序项目 Controller 不存在或无法创建", exception);
            return null;
        }
    }
}
