package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayPaceDTO;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStoreDTO;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStrategyDTO;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDataflowRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreOnchainSummaryRes;

import java.util.List;

/**
 * 门店展示配置领域服务
 *
 * <p>门店数据累加配置的领域逻辑单一权威: 指标/节奏配置读写、选中门店判定(Redis 缓存)、
 * 累加任务随机抽样(growTick)、四类门店出参的演示值叠加(overlay 家族)</p>
 *
 * @author noah
 */
public interface StoreDisplayDomain {

    /**
     * 查全部指标策略(缺行补枚举默认值)
     *
     * <p>按枚举声明序返回 26 项, 库中缺行的指标补默认值(停用/演示 0/增长 0),
     * 调用方无需判空; 展示值 = 真实 + 演示由调用方合成, 此处返回演示/配置</p>
     *
     * @return 策略列表
     */
    List<StoreDisplayStrategyDTO> listStrategiesWithDefault();

    /**
     * 查累加节奏配置
     *
     * @return 节奏配置, 无配置返回默认节奏(3 秒/3 个)
     */
    StoreDisplayPaceDTO getPace();

    /**
     * 保存指标策略(按指标编码逐行 upsert, 保留库中未提交的指标不动)
     *
     * @param strategies 策略列表(指标编码必为枚举内合法值)
     */
    void saveStrategies(List<StoreDisplayStrategyDTO> strategies);

    /**
     * 保存累加节奏配置(scene=STORE_DISPLAY + scope=GLOBAL 定位行)
     *
     * @param pace 节奏配置
     */
    void savePace(StoreDisplayPaceDTO pace);

    /**
     * 查全部选中门店
     *
     * @return 选中门店列表, 无数据返回空列表
     */
    List<StoreDisplayStoreDTO> listSelectedStores();

    /**
     * 添加选中门店并驱逐选中门店缓存
     *
     * @param store 选中门店
     */
    void addStore(StoreDisplayStoreDTO store);

    /**
     * 移除选中门店并驱逐选中门店缓存
     *
     * @param storeId 门店ID
     */
    void removeStore(Long storeId);

    /**
     * 判断门店是否被选中参与演示累加
     *
     * <p>Redis 缓存(键 bi:store:display:selected)命中直接判定; 缓存 miss 查库回填后判定;
     * 增删门店由 addStore/removeStore 驱逐缓存, 下次判定回源</p>
     *
     * @param storeId 门店ID
     * @return 是否选中门店, 入参 null 返回 false
     */
    boolean isSelectedStore(Long storeId);

    /**
     * 累加一块演示值(累加任务到点调用, 单事务)
     *
     * <p>从启用且增长值为正的指标中随机抽 pace.randomCount 个, 各自演示值累加增长值;
     * 节奏未配置/无候选时无变化返回 false</p>
     *
     * @return 抽中指标是否含 dataflow 类指标(直接 target=DATAFLOW, 或 ONCHAIN 双落点
     * applyToDataflowToo=true); 含则调用方触发推送, 否则静默
     */
    boolean growTick();

    /**
     * 门店经营数据流叠加演示值
     *
     * <p>DATAFLOW 块指标 + ONCHAIN 双落点指标(交易节点/可信存证)逐字段叠加:
     * 真实值(null 按 0) + 演示值</p>
     *
     * @param real 真实数据流出参, 可为 null
     * @return 叠加后的展示出参(新对象, 不改写入参), 入参 null 返回 null
     */
    StoreDataflowRes overlayDataflow(StoreDataflowRes real);

    /**
     * 门店上链统计叠加演示值
     *
     * <p>交易节点/可信存证两字段叠加, 演示值与数据流卡片同源(同一份配置);
     * 核验通过率不叠加</p>
     *
     * @param real 真实上链统计出参, 可为 null
     * @return 叠加后的展示出参(新对象, 不改写入参), 入参 null 返回 null
     */
    StoreOnchainSummaryRes overlayOnchain(StoreOnchainSummaryRes real);

    /**
     * 门店经营总览叠加演示值
     *
     * <p>OVERVIEW 块指标叠加到本期(current), 上期(previous)为上期真实值不叠加</p>
     *
     * @param real 真实经营总览出参, 可为 null
     * @return 叠加后的展示出参(新对象, 不改写入参), 入参 null 返回 null
     */
    StoreHomeOverviewRes overlayOverview(StoreHomeOverviewRes real);

    /**
     * 数据资源数据集概要叠加演示值
     *
     * <p>逐行按 datasetType 匹配 DATASET_* 指标叠加 total, 无匹配指标的行原样拷贝;
     * 返回新列表不改写传入行</p>
     *
     * @param real 真实数据集概要列表, 可为 null
     * @return 叠加后的展示列表(新列表新行, 不改写入参), 入参 null 返回 null
     */
    List<DatasetSummaryRes> overlayDatasetSummary(List<DatasetSummaryRes> real);

    /**
     * 指标演示累计值(配置查询用)
     *
     * <p>取指标当前累计演示值, 缺行 0 兜底; 真实值来源为 application 层聚合,
     * 展示值 = 真实 + 本值由调用方合成</p>
     *
     * @param typeCode 指标编码
     * @return 演示累计值, 指标未配置返回 0
     */
    long displayValue(String typeCode);
}
