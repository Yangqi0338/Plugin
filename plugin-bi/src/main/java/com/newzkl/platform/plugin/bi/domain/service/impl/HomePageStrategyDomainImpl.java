package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.HomePageRepository;
import com.newzkl.platform.plugin.bi.domain.service.HomePageStrategyDomain;
import com.newzkl.platform.plugin.bi.model.dto.HomePageBlockConfigDTO;
import com.newzkl.platform.plugin.bi.model.dto.HomePageRateConfigDTO;
import com.newzkl.platform.plugin.bi.model.dto.HomePageStrategyDTO;
import com.newzkl.platform.plugin.bi.model.enums.HomePageTypeEnum;
import com.newzkl.platform.plugin.bi.model.res.platform.PlatformHomePageRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.concurrent.ThreadLocalRandom;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 知链数据展示策略领域实现
 *
 * <p>策略项读侧以枚举为权威补默认行, 写侧按类型码/块逐行 upsert;
 * 确认率今日值缓存至 0 点过期, 过期后懒计算随机生成, 并发生成竞态允许</p>
 */
@Service
@RequiredArgsConstructor
public class HomePageStrategyDomainImpl implements HomePageStrategyDomain {

    private final HomePageRepository homePageRepository;

    @Override
    public List<HomePageStrategyDTO> listStrategiesWithDefault() {
        Map<String, HomePageStrategyDTO> existing = homePageRepository.listStrategies().stream()
                .filter(item -> item.getTypeCode() != null)
                .collect(Collectors.toMap(item -> item.getTypeCode().name(), Function.identity()));
        List<HomePageStrategyDTO> result = new ArrayList<>(HomePageTypeEnum.values().length);
        for (HomePageTypeEnum type : HomePageTypeEnum.values()) {
            HomePageStrategyDTO row = existing.get(type.name());
            if (row == null) {
                row = HomePageStrategyDTO.builder()
                        .typeCode(type)
                        .enabled(false)
                        .demoValue(0L)
                        .growthValue(0)
                        .sort(type.ordinal())
                        .build();
            }
            result.add(row);
        }
        return result;
    }

    @Override
    public List<HomePageBlockConfigDTO> listBlockConfigsWithDefault() {
        Map<String, HomePageBlockConfigDTO> existing = homePageRepository.listBlockConfigs().stream()
                .filter(item -> item.getBlock() != null)
                .collect(Collectors.toMap(HomePageBlockConfigDTO::getBlock, Function.identity()));
        List<HomePageBlockConfigDTO> result = new ArrayList<>(HomePageTypeEnum.blocks().size());
        for (HomePageTypeEnum.Block block : HomePageTypeEnum.blocks()) {
            HomePageBlockConfigDTO row = existing.get(block.getCode());
            if (row == null) {
                // 间隔 0 = 未配置, 调度侧视为永不触发
                row = HomePageBlockConfigDTO.builder()
                        .block(block.getCode())
                        .intervalSeconds(0)
                        .randomCount(0)
                        .build();
            }
            result.add(row);
        }
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void saveStrategies(List<HomePageStrategyDTO> strategies) {
        if (CollUtil.isEmpty(strategies)) {
            return;
        }
        for (HomePageStrategyDTO strategy : strategies) {
            homePageRepository.upsertStrategy(strategy);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void saveBlockConfigs(List<HomePageBlockConfigDTO> blockConfigs) {
        if (CollUtil.isEmpty(blockConfigs)) {
            return;
        }
        for (HomePageBlockConfigDTO blockConfig : blockConfigs) {
            homePageRepository.upsertBlockConfig(blockConfig);
        }
    }

    @Override
    public void saveRateConfig(BigDecimal minRate, BigDecimal maxRate) {
        homePageRepository.saveRateConfig(HomePageRateConfigDTO.builder()
                .minRate(minRate)
                .maxRate(maxRate)
                .build());
        // 保存即生效: 驱逐今日值缓存, 下次读取在新区间内重新随机
        homePageRepository.deleteTodayRate();
    }

    @Override
    public HomePageRateConfigDTO getRateConfig() {
        return homePageRepository.getRateConfig();
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void saveConfig(List<HomePageStrategyDTO> strategies, List<HomePageBlockConfigDTO> blockConfigs,
                           BigDecimal minRate, BigDecimal maxRate) {
        saveStrategies(strategies);
        saveBlockConfigs(blockConfigs);
        // 区间未提交时不修改确认率配置
        if (minRate != null && maxRate != null) {
            saveRateConfig(minRate, maxRate);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public boolean growBlock(HomePageTypeEnum.Block block) {
        HomePageBlockConfigDTO config = listBlockConfigsWithDefault().stream()
                .filter(item -> block.getCode().equals(item.getBlock()))
                .findFirst().orElse(null);
        if (config == null || config.getRandomCount() == null || config.getRandomCount() <= 0) {
            return false;
        }
        // 参与抽样: 本块启用且单次增长值为正(增长值非正的项选中无变化, 不触发空推送)
        List<HomePageStrategyDTO> candidates = listStrategiesWithDefault().stream()
                .filter(item -> block == item.getTypeCode().getBlock())
                .filter(item -> Boolean.TRUE.equals(item.getEnabled()))
                .filter(item -> item.getGrowthValue() != null && item.getGrowthValue() > 0)
                .toList();
        if (candidates.isEmpty()) {
            return false;
        }
        int sampleCount = Math.min(config.getRandomCount(), candidates.size());
        List<HomePageStrategyDTO> sampled = new ArrayList<>(candidates);
        Collections.shuffle(sampled);
        for (HomePageStrategyDTO item : sampled.subList(0, sampleCount)) {
            long demoValue = item.getDemoValue() == null ? 0L : item.getDemoValue();
            homePageRepository.updateDemoValue(item.getTypeCode().name(), demoValue + item.getGrowthValue());
        }
        return true;
    }

    @Override
    public PlatformHomePageRes overlay(PlatformHomePageRes real) {
        if (real == null) {
            return null;
        }
        // 缓存内对象是共享引用, 叠加在拷贝上进行, 不得改写缓存值
        PlatformHomePageRes res = TransferUtils.transfer(real, PlatformHomePageRes::new);
        for (HomePageStrategyDTO strategy : listStrategiesWithDefault()) {
            Long realValue = strategy.getTypeCode().getReader().apply(res);
            long demoValue = strategy.getDemoValue() == null ? 0L : strategy.getDemoValue();
            long display = (realValue == null ? 0L : realValue) + demoValue;
            strategy.getTypeCode().getWriter().accept(res, display);
        }
        res.setConfirmRate(todayConfirmRate());
        return res;
    }

    @Override
    public BigDecimal todayConfirmRate() {
        HomePageRateConfigDTO config = homePageRepository.getRateConfig();
        if (config == null || config.getMinRate() == null || config.getMaxRate() == null) {
            return null;
        }
        BigDecimal todayRate = homePageRepository.getTodayRate();
        if (todayRate != null) {
            return todayRate;
        }
        // 今日值缓存至 0 点过期, 跨天自动重新随机; 多实例并发生成竞态允许, 值均合法
        todayRate = randomRate(config.getMinRate(), config.getMaxRate());
        homePageRepository.saveTodayRate(todayRate, secondsUntilMidnight());
        return todayRate;
    }

    /**
     * 距下一个 0 点的秒数(今日值缓存 TTL)
     *
     * @return 过期秒数, 至少为 1
     */
    private long secondsUntilMidnight() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay();
        return Math.max(1, Duration.between(now, nextMidnight).getSeconds());
    }

    /**
     * 区间内随机取百分数(两位小数, 四舍五入)
     *
     * @param minRate 区间下限
     * @param maxRate 区间上限
     * @return 区间内随机值
     */
    private BigDecimal randomRate(BigDecimal minRate, BigDecimal maxRate) {
        double min = minRate.doubleValue();
        double max = maxRate.doubleValue();
        double value = min + (max - min) * ThreadLocalRandom.current().nextDouble();
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }
}
