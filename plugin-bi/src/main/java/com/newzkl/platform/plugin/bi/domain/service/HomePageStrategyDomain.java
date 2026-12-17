package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.dto.HomePageBlockConfigDTO;
import com.newzkl.platform.plugin.bi.model.dto.HomePageRateConfigDTO;
import com.newzkl.platform.plugin.bi.model.dto.HomePageStrategyDTO;
import com.newzkl.platform.plugin.bi.model.enums.HomePageTypeEnum;
import com.newzkl.platform.plugin.bi.model.res.platform.PlatformHomePageRes;

import java.math.BigDecimal;
import java.util.List;

/**
 * 知链数据展示策略领域服务
 *
 * <p>演示增长策略项 / 块配置的读取与保存, 以及近30日存证确认率的每日懒计算</p>
 */
public interface HomePageStrategyDomain {

    /**
     * 查全部策略项(缺行补枚举默认值)
     *
     * <p>按枚举声明序返回 15 项, 库中缺行的类型补默认值(停用/演示 0/增长 0),
     * 调用方无需判空</p>
     *
     * @return 策略项列表
     */
    List<HomePageStrategyDTO> listStrategiesWithDefault();

    /**
     * 查全部块配置(缺行补默认值)
     *
     * <p>三块各一项, 库中缺行的块补默认值(间隔 0/个数 0, 调度侧视为未配置不触发)</p>
     *
     * @return 块配置列表
     */
    List<HomePageBlockConfigDTO> listBlockConfigsWithDefault();

    /**
     * 保存策略项(按类型码 upsert, 保留库中未提交的类型不动)
     *
     * @param strategies 策略项列表(类型码必为枚举内合法值)
     */
    void saveStrategies(List<HomePageStrategyDTO> strategies);

    /**
     * 保存块配置(按块 upsert)
     *
     * @param blockConfigs 块配置列表
     */
    void saveBlockConfigs(List<HomePageBlockConfigDTO> blockConfigs);

    /**
     * 保存确认率区间配置并驱逐今日值缓存
     *
     * <p>保存即生效, 下次读取在新区间内重新随机</p>
     *
     * @param minRate 区间下限(百分数, 两位小数)
     * @param maxRate 区间上限(百分数, 两位小数)
     */
    void saveRateConfig(BigDecimal minRate, BigDecimal maxRate);

    /**
     * 查确认率区间配置
     *
     * @return 确认率区间, 未配置返回 null
     */
    HomePageRateConfigDTO getRateConfig();

    /**
     * 整包保存展示策略配置(单事务)
     *
     * <p>策略项 + 块配置必存; 确认率区间与上限同为 null 时跳过不修改</p>
     *
     * @param strategies   策略项列表
     * @param blockConfigs 块配置列表
     * @param minRate      确认率区间下限, 可为 null
     * @param maxRate      确认率区间上限, 可为 null
     */
    void saveConfig(List<HomePageStrategyDTO> strategies, List<HomePageBlockConfigDTO> blockConfigs,
                    BigDecimal minRate, BigDecimal maxRate);

    /**
     * 增长一块(调度到点调用, 单事务)
     *
     * <p>从该块启用且增长值为正的项中随机抽 randomCount 个, 各自演示值累加增长值;
     * 未配置/无启用项/抽样个数为 0 时无变化返回 false</p>
     *
     * @param block 策略块
     * @return 是否有演示值变化(变化才触发推送)
     */
    boolean growBlock(HomePageTypeEnum.Block block);

    /**
     * 展示值叠加演示数据
     *
     * <p>15 个策略字段 = 真实值(null 按 0) + 演示值; 真实来源为 null 的字段直接取演示值;
     * confirmRate 换为确认率配置今日值; 未保存配置时演示值全 0, 展示与真实一致</p>
     *
     * @param real 真实聚合快照, 可为 null
     * @return 叠加后的展示快照(新对象, 不改写入参), 入参 null 返回 null
     */
    PlatformHomePageRes overlay(PlatformHomePageRes real);

    /**
     * 近30日存证确认率(每日懒计算)
     *
     * <p>未配置返回 null; 今日值缓存至 0 点过期, 过期后首次读取按区间重新随机(两位小数),
     * 多实例并发生成竞态允许, 值均合法</p>
     *
     * @return 今日确认率, 未配置返回 null
     */
    BigDecimal todayConfirmRate();
}
