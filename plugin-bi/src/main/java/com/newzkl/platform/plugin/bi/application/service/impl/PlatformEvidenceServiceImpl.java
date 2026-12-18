package com.newzkl.platform.plugin.bi.application.service.impl;

import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.plugin.bi.action.config.BiProperties;
import com.newzkl.platform.plugin.bi.application.service.PlatformEvidenceService;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.adapt.api.BiStatPushApi;
import com.newzkl.platform.plugin.bi.domain.service.HomePageStrategyDomain;
import com.newzkl.platform.plugin.bi.domain.service.PlatformEvidenceStatDomain;
import com.newzkl.platform.plugin.bi.domain.service.WorkbenchStatDomain;
import com.newzkl.platform.plugin.bi.model.dto.HomePageBlockConfigDTO;
import com.newzkl.platform.plugin.bi.model.dto.HomePageRateConfigDTO;
import com.newzkl.platform.plugin.bi.model.dto.HomePageStrategyDTO;
import com.newzkl.platform.plugin.bi.model.dto.platform.WorkbenchStatConfigDTO;
import com.newzkl.platform.plugin.bi.model.enums.HomePageTypeEnum;
import com.newzkl.platform.plugin.bi.model.enums.WorkbenchStatTypeEnum;
import com.newzkl.platform.plugin.bi.model.req.platform.HomePageConfigSaveReq;
import com.newzkl.platform.plugin.bi.model.req.platform.WorkbenchStatConfigSaveReq;
import com.newzkl.platform.plugin.bi.model.res.platform.AiWorkbenchLandingRes;
import com.newzkl.platform.plugin.bi.model.res.platform.HomePageConfigRes;
import com.newzkl.platform.plugin.bi.model.res.platform.PlatformHomePageRes;
import com.newzkl.platform.plugin.bi.model.res.platform.WorkbenchStatConfigRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 平台可信存证网络应用编排实现
 *
 * <p>平台级数字不按主体过滤, 缓存为全局单键(与 admin 首页同风格);
 * 缓存只装真实聚合, 演示值叠加在缓存外层(增长 tick 清缓存前不串旧演示值);
 * 推送触发经 {@link BiStatPushApi} 广播, 与 MQ 数据变动链路无关</p>
 */
@Service("BIPlatformEvidenceService")
@RequiredArgsConstructor
public class PlatformEvidenceServiceImpl implements PlatformEvidenceService {

    private final PlatformEvidenceStatDomain platformEvidenceStatDomain;
    private final HomePageStrategyDomain homePageStrategyDomain;
    private final WorkbenchStatDomain workbenchStatDomain;
    private final BiStatPushApi biStatPushApi;

    /** 数字底座首页(数据汇聚中心): 缓存只装真实聚合, 演示值叠加在缓存外层 */
    @Override
    public PlatformHomePageRes homePage() {
        return homePageStrategyDomain.overlay(realHomePage());
    }

    /** AI 工作台落地页统计: 直通领域聚合, 无演示叠加无缓存 (非登录开放, 口径即真实值) */
    @Override
    public AiWorkbenchLandingRes aiWorkbenchLanding() {
        return platformEvidenceStatDomain.aiWorkbenchLanding();
    }

    /** AI 工作台统计卡片: 真实聚合 + 演示值叠加, 无缓存(卡片少实时算) */
    @Override
    public AiWorkbenchLandingRes aiWorkbenchStat() {
        return workbenchStatDomain.overlay(platformEvidenceStatDomain.aiWorkbenchLanding());
    }

    /** AI 工作台统计卡片演示配置查询: 真实值实时算, 展示值 = 真实(null 按 0) + 演示 */
    @Override
    public List<WorkbenchStatConfigRes> workbenchStatConfig() {
        AiWorkbenchLandingRes real = platformEvidenceStatDomain.aiWorkbenchLanding();
        List<WorkbenchStatConfigRes> result = new ArrayList<>(WorkbenchStatTypeEnum.values().length);
        for (WorkbenchStatConfigDTO config : workbenchStatDomain.listWithDefault()) {
            WorkbenchStatConfigRes item = new WorkbenchStatConfigRes();
            item.setTypeCode(config.getTypeCode());
            item.setLabel(config.getTypeCode().getLabel());
            Long realValue = config.getTypeCode().getReader().apply(real);
            item.setRealValue(realValue == null ? 0L : realValue);
            item.setDemoValue(config.getDemoValue());
            item.setDisplayValue(item.getRealValue()
                    + (config.getDemoValue() == null ? 0L : config.getDemoValue()));
            result.add(item);
        }
        return result;
    }

    /** AI 工作台统计卡片演示配置保存: 逐项 upsert, 保存即生效(读侧无缓存) */
    @Override
    public void saveWorkbenchStatConfig(WorkbenchStatConfigSaveReq req) {
        List<WorkbenchStatConfigDTO> configs = req.getItems().stream().map(item -> {
            WorkbenchStatConfigDTO config = new WorkbenchStatConfigDTO();
            config.setTypeCode(item.getTypeCode());
            config.setDemoValue(item.getDemoValue());
            config.setSort(item.getTypeCode().ordinal());
            return config;
        }).toList();
        workbenchStatDomain.saveConfigs(configs);
    }

    /** 知链数据展示策略配置查询: 块节奏 + 策略项(展示值实时算) + 确认率区间 */
    @Override
    public HomePageConfigRes homePageConfig() {
        List<HomePageBlockConfigDTO> blockConfigs = homePageStrategyDomain.listBlockConfigsWithDefault();
        Map<String, HomePageBlockConfigDTO> blockMap = blockConfigs.stream()
                .collect(Collectors.toMap(HomePageBlockConfigDTO::getBlock, Function.identity()));
        // 真实值复用首页真实聚合缓存, 展示数值列 = 真实(null 按 0) + 演示
        PlatformHomePageRes real = realHomePage();
        Map<HomePageTypeEnum, Long> realValues = new EnumMap<>(HomePageTypeEnum.class);
        if (real != null) {
            for (HomePageTypeEnum type : HomePageTypeEnum.values()) {
                realValues.put(type, type.getReader().apply(real));
            }
        }
        HomePageConfigRes res = new HomePageConfigRes();
        List<HomePageConfigRes.BlockRes> blocks = new ArrayList<>();
        for (HomePageTypeEnum.Block block : HomePageTypeEnum.blocks()) {
            HomePageConfigRes.BlockRes blockRes = new HomePageConfigRes.BlockRes();
            blockRes.setBlock(block);
            HomePageBlockConfigDTO blockConfig = blockMap.get(block);
            blockRes.setIntervalSeconds(blockConfig == null ? 0 : blockConfig.getIntervalSeconds());
            blockRes.setRandomCount(blockConfig == null ? 0 : blockConfig.getRandomCount());
            List<HomePageConfigRes.ItemRes> items = new ArrayList<>();
            for (HomePageStrategyDTO strategy : homePageStrategyDomain.listStrategiesWithDefault()) {
                if (block != strategy.getTypeCode().getBlock()) {
                    continue;
                }
                HomePageConfigRes.ItemRes item = new HomePageConfigRes.ItemRes();
                item.setTypeCode(strategy.getTypeCode());
                item.setLabel(strategy.getTypeCode().getLabel());
                item.setEnabled(strategy.getEnabled());
                item.setDemoValue(strategy.getDemoValue());
                item.setGrowthValue(strategy.getGrowthValue());
                Long realValue = realValues.get(strategy.getTypeCode());
                long demoValue = strategy.getDemoValue() == null ? 0L : strategy.getDemoValue();
                item.setDisplayValue((realValue == null ? 0L : realValue) + demoValue);
                items.add(item);
            }
            blockRes.setItems(items);
            blocks.add(blockRes);
        }
        res.setBlocks(blocks);
        HomePageRateConfigDTO rateConfig = homePageStrategyDomain.getRateConfig();
        if (rateConfig != null) {
            HomePageConfigRes.RateRes rate = new HomePageConfigRes.RateRes();
            rate.setMinRate(rateConfig.getMinRate());
            rate.setMaxRate(rateConfig.getMaxRate());
            rate.setTodayRate(homePageStrategyDomain.todayConfirmRate());
            res.setRate(rate);
        }
        return res;
    }

    /** 知链数据展示策略配置整包保存: 单事务落库, 清缓存广播使在线大屏立即生效 */
    @Override
    public void saveHomePageConfig(HomePageConfigSaveReq req) {
        // 区间成对提交才修改确认率配置, 单边提交视为参数错误
        ThrowsException.isTrue(req.getMinRate() == null ^ req.getMaxRate() == null,
                BaseErrorCode.PARAM, "确认率区间必须成对提交");
        if (req.getMinRate() != null) {
            ThrowsException.isTrue(req.getMinRate().compareTo(req.getMaxRate()) > 0,
                    BaseErrorCode.PARAM, "确认率区间下限不能大于上限");
        }
        List<HomePageBlockConfigDTO> blockConfigs = req.getBlocks().stream()
                .map(block -> HomePageBlockConfigDTO.builder()
                        .block(block.getBlock().getCode())
                        .intervalSeconds(block.getIntervalSeconds())
                        .randomCount(block.getRandomCount())
                        .build())
                .toList();
        List<HomePageStrategyDTO> strategies = req.getBlocks().stream()
                .flatMap(block -> block.getItems().stream()
                        .map(item -> HomePageStrategyDTO.builder()
                                .typeCode(item.getTypeCode())
                                .enabled(item.getEnabled())
                                .demoValue(item.getDemoValue())
                                .growthValue(item.getGrowthValue())
                                .sort(item.getTypeCode().ordinal())
                                .build()))
                .toList();
        homePageStrategyDomain.saveConfig(strategies, blockConfigs, req.getMinRate(), req.getMaxRate());
        // 配置生效: 清缓存 + 广播, 与手动推送同一链路
        BiCache.evict(RedisEnum.Key.BI_PLATFORM_HOME_PAGE.getCode(),
                RedisEnum.Key.BI_PLATFORM_EVIDENCE.getCode());
        biStatPushApi.publishPush();
    }

    /**
     * 首页真实聚合(缓存内值, 不含演示叠加)
     *
     * @return 真实聚合快照
     */
    private PlatformHomePageRes realHomePage() {
        String key = RedisEnum.Key.BI_PLATFORM_HOME_PAGE.getCode();
        return BiCache.getOrSet(key, BiProperties.evidenceCacheTtl, platformEvidenceStatDomain::homePage);
    }

    /** 管理后台触发推送: 清缓存 + 广播触发信号, 各实例收到后重聚合推帧 */
    @Override
    public void pushHomePage() {
        BiCache.evict(RedisEnum.Key.BI_PLATFORM_HOME_PAGE.getCode(), RedisEnum.Key.BI_PLATFORM_EVIDENCE.getCode());
        biStatPushApi.publishPush();
    }
}
