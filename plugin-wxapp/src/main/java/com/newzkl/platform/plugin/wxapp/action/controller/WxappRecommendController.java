package com.newzkl.platform.plugin.wxapp.action.controller;

import com.newzkl.platform.base.biz.goods.action.cmd.RecommendCmd;
import com.newzkl.platform.base.biz.goods.domain.recommend.service.RecommendDomain;
import com.newzkl.platform.base.biz.goods.model.goods.vo.recommend.RecommendGoodsVO;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小程序推荐位接口
 */
@RestController
@RequestMapping("/wxapi/goods/recommend")
@RequiredArgsConstructor
public class WxappRecommendController {

    private final RecommendDomain recommendDomain;

    /**
     * 推荐位商品列表
     *
     * @param command 查询命令
     * @return 推荐位商品列表
     */
    @PostMapping("/recommendList")
    public PlatformResult<List<RecommendGoodsVO>> recommendList(
            @Validated @RequestBody RecommendCmd.ListCommand command) {
        return PlatformResult.success(recommendDomain.recommendList(command.getType()));
    }
}
