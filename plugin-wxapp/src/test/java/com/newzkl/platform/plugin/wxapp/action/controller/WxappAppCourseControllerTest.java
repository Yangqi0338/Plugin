package com.newzkl.platform.plugin.wxapp.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.course.domain.service.CourseDomain;
import com.newzkl.platform.base.biz.course.model.course.query.CourseQuery;
import com.newzkl.platform.base.biz.course.model.course.res.AppCourseRes;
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
class WxappAppCourseControllerTest {

    @Mock
    private CourseDomain courseDomain;

    @Test
    void anonymousAppCoursePageUsesDomain() throws Exception {
        Object controller = newController();
        if (controller == null) {
            return;
        }
        AppCourseRes course = new AppCourseRes();
        course.setId(30L);
        Page<AppCourseRes> page = new Page<>();
        page.setRecords(List.of(course));
        when(courseDomain.appPageQuery(any())).thenReturn(page);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(post("/wxapi/appCourse/page")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].id").value(30));
        verify(courseDomain).appPageQuery(any(CourseQuery.class));
    }

    @Test
    void anonymousAppCourseDetailUsesPathId() throws Exception {
        Object controller = newController();
        if (controller == null) {
            return;
        }
        AppCourseRes course = new AppCourseRes();
        course.setId(30L);
        when(courseDomain.appGetById(30L)).thenReturn(course);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/wxapi/appCourse/get/30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(30));
        verify(courseDomain).appGetById(30L);
    }

    private Object newController() {
        try {
            return Class.forName("com.newzkl.platform.plugin.wxapp.action.controller.WxappAppCourseController")
                    .getConstructor(CourseDomain.class).newInstance(courseDomain);
        } catch (ReflectiveOperationException exception) {
            fail("小程序 C 端课程 Controller 不存在或无法创建", exception);
            return null;
        }
    }
}
