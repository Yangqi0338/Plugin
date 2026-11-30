package com.newzkl.platform.plugin.wxapp.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.service.ArticleDomain;
import com.newzkl.platform.base.biz.content.model.query.ArticleQuery;
import com.newzkl.platform.base.biz.content.model.res.ArticleRes;
import com.newzkl.platform.base.biz.content.model.res.ArticleVO;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class WxappArticleControllerTest {

    @Mock
    private ArticleDomain articleDomain;

    @Test
    void anonymousArticlePageUsesDomain() throws Exception {
        Object controller = newController();
        if (controller == null) {
            return;
        }
        ArticleRes article = new ArticleRes();
        article.setId(20L);
        Page<ArticleRes> page = new Page<>();
        page.setRecords(List.of(article));
        when(articleDomain.getArticlePage(any())).thenReturn(page);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(post("/wxapi/admin/article/page")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].id").value(20));
        verify(articleDomain).getArticlePage(any(ArticleQuery.class));
    }

    @Test
    void anonymousArticleHotListUsesDomain() throws Exception {
        Object controller = newController();
        if (controller == null) {
            return;
        }
        ArticleVO article = new ArticleVO();
        article.setId(21L);
        when(articleDomain.getArticleHotList()).thenReturn(List.of(article));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(get("/wxapi/admin/article/hotList"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(21));
        verify(articleDomain).getArticleHotList();
    }

    @Test
    void anonymousArticleDetailUsesRequestId() throws Exception {
        Object controller = newController();
        if (controller == null) {
            return;
        }
        ArticleRes article = new ArticleRes();
        article.setId(22L);
        when(articleDomain.getArticleById(22L)).thenReturn(article);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(get("/wxapi/admin/article/getArticleById").param("id", "22"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(22));
        verify(articleDomain).getArticleById(22L);
    }

    private Object newController() {
        try {
            return Class.forName("com.newzkl.platform.plugin.wxapp.action.controller.WxappArticleController")
                    .getConstructor(ArticleDomain.class).newInstance(articleDomain);
        } catch (ReflectiveOperationException exception) {
            fail("小程序文章 Controller 不存在或无法创建", exception);
            return null;
        }
    }
}
