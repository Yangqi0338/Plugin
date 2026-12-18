package com.newzkl.platform.plugin.bi.application.service;

import com.newzkl.platform.plugin.bi.model.req.platform.HomePageConfigSaveReq;
import com.newzkl.platform.plugin.bi.model.req.platform.WorkbenchStatConfigSaveReq;
import com.newzkl.platform.plugin.bi.model.res.platform.AiWorkbenchLandingRes;
import com.newzkl.platform.plugin.bi.model.res.platform.HomePageConfigRes;
import com.newzkl.platform.plugin.bi.model.res.platform.PlatformHomePageRes;
import com.newzkl.platform.plugin.bi.model.res.platform.WorkbenchStatConfigRes;

import java.util.List;

/**
 * 数字底座首页数据应用编排服务(平台级, 与门店无关)
 */
public interface PlatformEvidenceService {

    /**
     * 数字底座首页(数据汇聚中心)总览, 供 SSE 推送帧与首屏快照复用
     *
     * @return 页面全量指标
     */
    PlatformHomePageRes homePage();

    /**
     * 数字中台 AI 工作台落地页统计 (非登录开放)
     *
     * @return 落地页三卡片指标
     */
    AiWorkbenchLandingRes aiWorkbenchLanding();

    /**
     * 数字中台 AI 工作台统计卡片 (管理后台, 展示值 = 真实聚合 + 后台配置演示值)
     *
     * @return 五卡片指标(已叠加演示值)
     */
    AiWorkbenchLandingRes aiWorkbenchStat();

    /**
     * 查 AI 工作台统计卡片演示配置
     *
     * @return 逐卡片配置(真实值/演示值/展示值), 每个卡片类型固定一条
     */
    List<WorkbenchStatConfigRes> workbenchStatConfig();

    /**
     * 保存 AI 工作台统计卡片演示配置 (逐项保存, 保存即生效)
     *
     * @param req 配置保存请求
     */
    void saveWorkbenchStatConfig(WorkbenchStatConfigSaveReq req);

    /**
     * 触发数字底座首页统计推送(管理后台调用)
     *
     * <p>清本地缓存并广播推送信号, 各实例重聚合后推给自己的 SSE 连接; 无连接实例只做清缓存</p>
     */
    void pushHomePage();

    /**
     * 查知链数据展示策略配置
     *
     * @return 两块策略配置 + 确认率配置, 展示数值列实时计算
     */
    HomePageConfigRes homePageConfig();

    /**
     * 整包保存知链数据展示策略配置
     *
     * <p>保存即生效: 清统计缓存并广播推送, 在线大屏立刻见新值</p>
     *
     * @param req 配置保存请求
     */
    void saveHomePageConfig(HomePageConfigSaveReq req);
}
