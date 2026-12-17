package com.newzkl.platform.plugin.bi.action.controller;

import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.action.stream.BiStatSseRegistry;
import com.newzkl.platform.plugin.bi.application.service.PlatformEvidenceService;
import com.newzkl.platform.plugin.bi.model.req.platform.HomePageConfigSaveReq;
import com.newzkl.platform.plugin.bi.model.res.platform.AiWorkbenchLandingRes;
import com.newzkl.platform.plugin.bi.model.res.platform.HomePageConfigRes;
import com.newzkl.platform.plugin.bi.model.res.platform.PlatformHomePageRes;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 数字底座首页(数据汇聚中心)数据推送控制器
 *
 * <p>区块链数据展示链路统一入口: SSE 订阅 / HTTP 兜底 / 手动推送;
 * 全平台级统计, 与门店无关</p>
 */
@RestController("biBlockchainController")
@RequestMapping("/bi/blockchain")
@RequiredArgsConstructor
public class BlockchainController {
    private final PlatformEvidenceService biAppService;
    private final BiStatSseRegistry biStatSseRegistry;

    /**
     * 订阅数字底座首页统计推送
     *
     * <p>事件格式 {@code event: stat, data: {页面全量指标 JSON}};
     * 每 25 秒一条注释心跳, 连接 30 分钟超时后由客户端重连</p>
     *
     * @return SSE 连接
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        ThrowsException.isNull(SecurityUtils.getAccountId(), BaseErrorCode.USER_NOT_LOGIN, "请先登录");
        SseEmitter emitter = biStatSseRegistry.register();
        // 连接建立先推一帧当前快照; 首帧失败不断连, 后续脏标记窗口会补推
        PlatformHomePageRes frame = biAppService.homePage();
        if (frame != null) {
            biStatSseRegistry.sendTo(emitter, frame);
        }
        return emitter;
    }

    /**
     * 页面全量指标一次性拉取(HTTP 兜底, 供不支持 SSE 的场景与首屏刷新)
     *
     * @return 页面全量指标
     */
    @GetMapping("/homepage")
    public PlatformResult<PlatformHomePageRes> homePage() {
        return PlatformResult.success(biAppService.homePage());
    }

    /**
     * 触发数字底座首页统计推送
     */
    @PostMapping("/homepage/push")
    public PlatformResult<Void> pushHomePage() {
        biAppService.pushHomePage();
        return PlatformResult.success();
    }

    /**
     * 数字中台 AI 工作台落地页统计 (非登录开放)
     *
     * <p>落地页顶部三卡片指标: 入驻供应商/链上存证/今日 AI 生成;
     * 非登录可查依赖入口侧 Nacos platform.secure.skipUrl 放行本路径</p>
     *
     * @return 落地页三卡片指标
     */
    @GetMapping("/aiWorkbench")
    public PlatformResult<AiWorkbenchLandingRes> aiWorkbench() {
        return PlatformResult.success(biAppService.aiWorkbenchLanding());
    }

    // ==================== 知链数据展示策略 ====================

    /**
     * 知链数据展示策略配置
     */
    @PostMapping("/homepage/config")
    @RoleLimit(client = {AccountEnum.Client.ADMIN})
    public PlatformResult<HomePageConfigRes> demoConfig() {
        return PlatformResult.success(biAppService.homePageConfig());
    }

    /**
     * 保存知链数据展示策略配置
     */
    @PostMapping("/homepage/config/save")
    @RoleLimit(client = {AccountEnum.Client.ADMIN})
    public PlatformResult<Void> saveDemoConfig(@Valid @RequestBody HomePageConfigSaveReq req) {
        biAppService.saveHomePageConfig(req);
        return PlatformResult.success();
    }
}
