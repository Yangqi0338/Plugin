package com.newzkl.platform.plugin.bi.domain.adapt.repository;

import com.newzkl.platform.plugin.bi.model.dto.HomePageBlockConfigDTO;
import com.newzkl.platform.plugin.bi.model.dto.HomePageRateConfigDTO;
import com.newzkl.platform.plugin.bi.model.dto.HomePageStrategyDTO;

import java.math.BigDecimal;
import java.util.List;

/**
 * 知链数据展示策略仓储
 *
 * <p>策略项 / 块配置走库, 确认率配置与今日值走缓存(Redis), 收发 DTO 不见 DO</p>
 */
public interface HomePageRepository {

    /**
     * 查全部策略项
     *
     * @return 策略项列表(按排序号升序), 无数据返回空列表
     */
    List<HomePageStrategyDTO> listStrategies();

    /**
     * 按类型码取单个策略项
     *
     * @param typeCode 数据类型存储码
     * @return 策略项, 无数据返回 null
     */
    HomePageStrategyDTO getStrategy(String typeCode);

    /**
     * 插入或更新单个策略项
     *
     * @param strategy 策略项(含类型码), 存在则按类型码覆盖更新, 不存在则插入
     */
    void upsertStrategy(HomePageStrategyDTO strategy);

    /**
     * 按类型码更新当前累计演示值
     *
     * @param typeCode  数据类型存储码
     * @param demoValue 新的累计演示值
     */
    void updateDemoValue(String typeCode, Long demoValue);

    /**
     * 查全部块配置
     *
     * @return 块配置列表, 无数据返回空列表
     */
    List<HomePageBlockConfigDTO> listBlockConfigs();

    /**
     * 插入或更新单个块配置
     *
     * @param blockConfig 块配置(含块), 存在则按块覆盖更新, 不存在则插入
     */
    void upsertBlockConfig(HomePageBlockConfigDTO blockConfig);

    /**
     * 查确认率区间配置
     *
     * @return 确认率区间, 未配置返回 null
     */
    HomePageRateConfigDTO getRateConfig();

    /**
     * 保存确认率区间配置(持久存储, 不设过期)
     *
     * @param rateConfig 确认率区间
     */
    void saveRateConfig(HomePageRateConfigDTO rateConfig);

    /**
     * 查确认率今日值缓存
     *
     * @return 今日值, 缓存不存在(跨天过期/未生成)返回 null
     */
    BigDecimal getTodayRate();

    /**
     * 写确认率今日值缓存(带过期时间, 至 0 点过期)
     *
     * @param rate       今日值
     * @param ttlSeconds 过期秒数
     */
    void saveTodayRate(BigDecimal rate, long ttlSeconds);

    /**
     * 驱逐确认率今日值缓存(保存新区间后下次读取在新区间内重新随机)
     */
    void deleteTodayRate();
}
