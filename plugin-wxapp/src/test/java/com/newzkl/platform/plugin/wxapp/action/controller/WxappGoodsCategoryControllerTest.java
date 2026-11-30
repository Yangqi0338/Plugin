package com.newzkl.platform.plugin.wxapp.action.controller;

import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.query.spu.SpuCategoryQuery;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.SpuCategoryVO;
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
class WxappGoodsCategoryControllerTest {

    @Mock
    private SpuDomain spuDomain;

    @Test
    void anonymousGoodsCategoryListUsesDomainTree() throws Exception {
        Object controller = newController();
        if (controller == null) {
            return;
        }
        SpuCategoryVO category = new SpuCategoryVO();
        category.setId(20L);
        category.setName("水果");
        when(spuDomain.categoryTree(any())).thenReturn(List.of(category));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(post("/wxapi/goods/category/categoryList")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(20))
                .andExpect(jsonPath("$.data[0].name").value("水果"));
        verify(spuDomain).categoryTree(any(SpuCategoryQuery.class));
    }

    private Object newController() {
        try {
            return Class.forName("com.newzkl.platform.plugin.wxapp.action.controller.WxappGoodsCategoryController")
                    .getConstructor(SpuDomain.class).newInstance(spuDomain);
        } catch (ReflectiveOperationException exception) {
            fail("小程序商品分类 Controller 不存在或无法创建", exception);
            return null;
        }
    }
}
