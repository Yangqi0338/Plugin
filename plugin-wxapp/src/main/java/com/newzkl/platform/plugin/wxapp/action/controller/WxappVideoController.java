package com.newzkl.platform.plugin.wxapp.action.controller;

import com.newzkl.platform.base.biz.content.domain.service.VideoDomain;
import com.newzkl.platform.base.biz.content.model.vo.RecommendVideoVO;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小程序视频接口
 */
@RestController
@RequestMapping("/wxapi/admin/video")
@RequiredArgsConstructor
public class WxappVideoController {

    private final VideoDomain videoDomain;

    /**
     * 视频推荐列表
     *
     * @return 推荐视频列表
     */
    @PostMapping("/getRecommendList")
    public PlatformResult<List<RecommendVideoVO>> getRecommendList() {
        return PlatformResult.success(videoDomain.getRecommendList());
    }
}
