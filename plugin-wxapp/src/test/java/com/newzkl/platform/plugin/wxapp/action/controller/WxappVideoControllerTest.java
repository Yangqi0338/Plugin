package com.newzkl.platform.plugin.wxapp.action.controller;

import com.newzkl.platform.base.biz.content.domain.service.VideoDomain;
import com.newzkl.platform.base.biz.content.model.vo.RecommendVideoVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
class WxappVideoControllerTest {

    @Mock
    private VideoDomain videoDomain;

    @Test
    void anonymousRecommendListReturnsOriginalResponseShape() throws Exception {
        RecommendVideoVO video = new RecommendVideoVO();
        video.setId(11L);
        video.setName("推荐视频");
        video.setVideoUrl("https://cdn.example.com/video.mp4");
        when(videoDomain.getRecommendList()).thenReturn(List.of(video));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new WxappVideoController(videoDomain)).build();

        mockMvc.perform(post("/wxapi/admin/video/getRecommendList"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(11))
                .andExpect(jsonPath("$.data[0].name").value("推荐视频"))
                .andExpect(jsonPath("$.data[0].videoUrl").value("https://cdn.example.com/video.mp4"));
        verify(videoDomain).getRecommendList();
    }

    @Test
    void anonymousRecommendListReturnsEmptyList() throws Exception {
        when(videoDomain.getRecommendList()).thenReturn(List.of());
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new WxappVideoController(videoDomain)).build();

        mockMvc.perform(post("/wxapi/admin/video/getRecommendList"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }
}
