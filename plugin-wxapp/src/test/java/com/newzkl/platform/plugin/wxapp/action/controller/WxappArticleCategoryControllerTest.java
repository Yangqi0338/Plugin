package com.newzkl.platform.plugin.wxapp.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.service.ArticleCategoryDomain;
import com.newzkl.platform.base.biz.content.model.query.ArticleCategoryQuery;
import com.newzkl.platform.base.biz.content.model.res.ArticleCategoryRes;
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
class WxappArticleCategoryControllerTest {

    @Mock
    private ArticleCategoryDomain articleCategoryDomain;

    @Test
    void anonymousArticleCategoryPageUsesDomain() throws Exception {
        Object controller = newController();
        if (controller == null) {
            return;
        }
        ArticleCategoryRes category = new ArticleCategoryRes();
        category.setId(20L);
        Page<ArticleCategoryRes> page = new Page<>();
        page.setRecords(List.of(category));
        when(articleCategoryDomain.getCategoryPage(any())).thenReturn(page);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(post("/wxapi/admin/article/category/page")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].id").value(20));
        verify(articleCategoryDomain).getCategoryPage(any(ArticleCategoryQuery.class));
    }

    private Object newController() {
        try {
            return Class.forName("com.newzkl.platform.plugin.wxapp.action.controller.WxappArticleCategoryController")
                    .getConstructor(ArticleCategoryDomain.class).newInstance(articleCategoryDomain);
        } catch (ReflectiveOperationException exception) {
            fail("小程序文章分类 Controller 不存在或无法创建", exception);
            return null;
        }
    }
}
