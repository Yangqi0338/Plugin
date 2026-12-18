package com.newzkl.platform.plugin.wxapp.action.controller;

import com.newzkl.platform.base.biz.goods.action.cmd.RecommendCmd;
import com.newzkl.platform.base.biz.goods.domain.recommend.service.RecommendDomain;
import com.newzkl.platform.base.biz.goods.model.goods.vo.recommend.RecommendGoodsVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.RecommendEnum;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class WxappRecommendControllerTest {

    @Mock
    private RecommendDomain recommendDomain;

    @Test
    void anonymousRecommendListUsesRequestedType() throws Exception {
        Object controller = newController();
        if (controller == null) {
            return;
        }
        RecommendGoodsVO goods = new RecommendGoodsVO();
        goods.setSpuId(60L);
        goods.setName("推荐商品");
        when(recommendDomain.recommendList(RecommendEnum.Type.GOOD_GOODS)).thenReturn(List.of(goods));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(post("/wxapi/goods/recommend/recommendList")
                        .contentType("application/json")
                        .content("{\"type\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].spuId").value(60))
                .andExpect(jsonPath("$.data[0].name").value("推荐商品"));
        verify(recommendDomain).recommendList(RecommendEnum.Type.GOOD_GOODS);
    }

    private Object newController() {
        try {
            return Class.forName("com.newzkl.platform.plugin.wxapp.action.controller.WxappRecommendController")
                    .getConstructor(RecommendDomain.class).newInstance(recommendDomain);
        } catch (ReflectiveOperationException exception) {
            fail("小程序推荐位 Controller 不存在或无法创建", exception);
            return null;
        }
    }
}
