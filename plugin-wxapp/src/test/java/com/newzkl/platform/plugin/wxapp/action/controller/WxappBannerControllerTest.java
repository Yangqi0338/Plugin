package com.newzkl.platform.plugin.wxapp.action.controller;

import com.newzkl.platform.base.biz.content.domain.service.BannerDomain;
import com.newzkl.platform.base.biz.content.model.res.BannerRes;
import com.newzkl.platform.base.common.ddd.model.enums.content.BannerBizType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class WxappBannerControllerTest {

    @Mock
    private BannerDomain bannerDomain;

    @InjectMocks
    private WxappBannerController controller;

    @Test
    void anonymousBannerListDelegatesBizType() throws Exception {
        BannerRes banner = new BannerRes();
        banner.setId(40L);
        banner.setImageUrl("https://cdn.example.com/banner.jpg");
        when(bannerDomain.listEnabled(BannerBizType.LECTURER_COURSE)).thenReturn(List.of(banner));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(post("/wxapi/admin/banner/list")
                        .contentType("application/json")
                        .content("{\"bizType\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(40))
                .andExpect(jsonPath("$.data[0].imageUrl").value("https://cdn.example.com/banner.jpg"));
        verify(bannerDomain).listEnabled(BannerBizType.LECTURER_COURSE);
    }
}
