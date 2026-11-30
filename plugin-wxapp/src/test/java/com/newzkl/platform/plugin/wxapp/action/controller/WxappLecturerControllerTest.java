package com.newzkl.platform.plugin.wxapp.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.course.domain.service.LecturerDomain;
import com.newzkl.platform.base.biz.course.model.lecturer.query.LecturerQuery;
import com.newzkl.platform.base.biz.course.model.lecturer.res.LecturerRes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class WxappLecturerControllerTest {

    @Mock
    private LecturerDomain lecturerDomain;

    @Test
    void anonymousLecturerPageUsesDomain() throws Exception {
        Object controller = newController();
        if (controller == null) {
            return;
        }
        LecturerRes lecturer = new LecturerRes();
        lecturer.setId(40L);
        Page<LecturerRes> page = new Page<>();
        page.setRecords(List.of(lecturer));
        when(lecturerDomain.pageQuery(any())).thenReturn(page);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(post("/wxapi/lecturer/page")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].id").value(40));
        verify(lecturerDomain).pageQuery(any(LecturerQuery.class));
    }

    @Test
    void anonymousLecturerDetailUsesPathId() throws Exception {
        Object controller = newController();
        if (controller == null) {
            return;
        }
        LecturerRes lecturer = new LecturerRes();
        lecturer.setId(40L);
        when(lecturerDomain.getById(40L)).thenReturn(lecturer);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/wxapi/lecturer/get/40"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(40));
        verify(lecturerDomain).getById(40L);
    }

    private Object newController() {
        try {
            return Class.forName("com.newzkl.platform.plugin.wxapp.action.controller.WxappLecturerController")
                    .getConstructor(LecturerDomain.class).newInstance(lecturerDomain);
        } catch (ReflectiveOperationException exception) {
            fail("小程序讲师 Controller 不存在或无法创建", exception);
            return null;
        }
    }
}
