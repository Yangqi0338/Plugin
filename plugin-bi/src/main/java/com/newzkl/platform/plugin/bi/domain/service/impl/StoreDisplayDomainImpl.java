package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StoreDisplayRepository;
import com.newzkl.platform.plugin.bi.domain.service.StoreDisplayDomain;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayPaceDTO;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStoreDTO;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStrategyDTO;
import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import com.newzkl.platform.plugin.bi.model.enums.StoreDisplayTypeEnum;
import com.newzkl.platform.plugin.bi.model.enums.StoreDisplayTypeEnum.StoreDisplayTarget;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDataflowRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeOverviewRes.TradeMetrics;
import com.newzkl.platform.plugin.bi.model.res.store.StoreOnchainSummaryRes;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 门店展示配置领域实现
 *
 * <p>指标策略读侧以枚举为权威补默认行, 写侧按指标编码逐行 upsert;
 * growTick 从启用指标中随机抽样累加演示值并按 dataflow 类命中决定是否推送;
 * overlay 家族全部在深拷贝出参上叠加, 不改写缓存内的真实值引用</p>
 *
 * @author noah
 */
@Slf4j
@Service
public class StoreDisplayDomainImpl implements StoreDisplayDomain {

    /** DATASET 块指标到数据集类型的映射(datasetType 匹配单一权威) */
    private static final Map<StoreDisplayTypeEnum, DatasetTypeEnum> DATASET_MAPPING = Map.of(
            StoreDisplayTypeEnum.DATASET_MEMBER, DatasetTypeEnum.MEMBER,
            StoreDisplayTypeEnum.DATASET_GOODS, DatasetTypeEnum.GOODS,
            StoreDisplayTypeEnum.DATASET_ORDER, DatasetTypeEnum.ORDER,
            StoreDisplayTypeEnum.DATASET_FULFILLMENT, DatasetTypeEnum.FULFILLMENT,
            StoreDisplayTypeEnum.DATASET_CONSUMPTION, DatasetTypeEnum.CONSUMPTION,
            StoreDisplayTypeEnum.DATASET_BEHAVIOR, DatasetTypeEnum.BEHAVIOR);

    private final StoreDisplayRepository storeDisplayRepository;
    private final Random random;

    /**
     * Spring 装配构造(默认随机源)
     *
     * @param storeDisplayRepository 门店展示配置仓储
     */
    @Autowired
    public StoreDisplayDomainImpl(StoreDisplayRepository storeDisplayRepository) {
        this(storeDisplayRepository, new Random());
    }

    /**
     * 测试构造(注入固定种子随机源, 抽样结果可复现)
     *
     * @param storeDisplayRepository 门店展示配置仓储
     * @param random                 随机源
     */
    StoreDisplayDomainImpl(StoreDisplayRepository storeDisplayRepository, Random random) {
        this.storeDisplayRepository = storeDisplayRepository;
        this.random = random;
    }

    @Override
    public List<StoreDisplayStrategyDTO> listStrategiesWithDefault() {
        Map<String, StoreDisplayStrategyDTO> existing = storeDisplayRepository.listStrategies().stream()
                .filter(item -> item.getTypeCode() != null)
                .collect(Collectors.toMap(item -> item.getTypeCode().name(), Function.identity()));
        List<StoreDisplayStrategyDTO> result = new ArrayList<>(StoreDisplayTypeEnum.values().length);
        for (StoreDisplayTypeEnum type : StoreDisplayTypeEnum.values()) {
            StoreDisplayStrategyDTO row = existing.get(type.name());
            if (row == null) {
                row = StoreDisplayStrategyDTO.builder()
                        .typeCode(type)
                        .typeName(type.getDesc())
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
    public StoreDisplayPaceDTO getPace() {
        return storeDisplayRepository.getPace();
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void saveStrategies(List<StoreDisplayStrategyDTO> strategies) {
        if (CollUtil.isEmpty(strategies)) {
            return;
        }
        for (StoreDisplayStrategyDTO strategy : strategies) {
            storeDisplayRepository.upsertStrategy(strategy);
        }
    }

    @Override
    public void savePace(StoreDisplayPaceDTO pace) {
        storeDisplayRepository.upsertPace(pace);
    }

    @Override
    public List<StoreDisplayStoreDTO> listSelectedStores() {
        return storeDisplayRepository.listStores();
    }

    @Override
    public void addStore(StoreDisplayStoreDTO store) {
        storeDisplayRepository.insertStore(store);
        // 增删后驱逐缓存, 下次 isSelectedStore 判定回源回填
        storeDisplayRepository.deleteSelectedStoreCache();
    }

    @Override
    public void removeStore(Long storeId) {
        storeDisplayRepository.deleteStore(storeId);
        storeDisplayRepository.deleteSelectedStoreCache();
    }

    @Override
    public boolean isSelectedStore(Long storeId) {
        if (storeId == null) {
            return false;
        }
        // 缓存键不存在(null)才回源回填; 空集合是有效缓存(当前无选中门店)
        Set<Long> cached = storeDisplayRepository.getSelectedStoreCache();
        if (cached == null) {
            Set<Long> storeIds = storeDisplayRepository.listStores().stream()
                    .map(StoreDisplayStoreDTO::getStoreId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            storeDisplayRepository.saveSelectedStoreCache(storeIds);
            return storeIds.contains(storeId);
        }
        return cached.contains(storeId);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public boolean growTick() {
        StoreDisplayPaceDTO pace = storeDisplayRepository.getPace();
        if (pace == null || pace.getRandomCount() == null || pace.getRandomCount() <= 0) {
            return false;
        }
        // 参与抽样: 启用且单次增长值为正(增长值非正的项选中无变化, 不触发空推送)
        List<StoreDisplayStrategyDTO> candidates = storeDisplayRepository.listStrategies().stream()
                .filter(item -> item.getTypeCode() != null)
                .filter(item -> Boolean.TRUE.equals(item.getEnabled()))
                .filter(item -> item.getGrowthValue() != null && item.getGrowthValue() > 0)
                .toList();
        if (candidates.isEmpty()) {
            return false;
        }
        int sampleCount = Math.min(pace.getRandomCount(), candidates.size());
        List<StoreDisplayStrategyDTO> sampled = new ArrayList<>(candidates);
        Collections.shuffle(sampled, random);
        boolean hitDataflow = false;
        for (StoreDisplayStrategyDTO item : sampled.subList(0, sampleCount)) {
            long demoValue = item.getDemoValue() == null ? 0L : item.getDemoValue();
            storeDisplayRepository.updateDemoValue(item.getTypeCode().name(), demoValue + item.getGrowthValue());
            StoreDisplayTypeEnum type = item.getTypeCode();
            if (type.getTarget() == StoreDisplayTarget.DATAFLOW || type.isApplyToDataflowToo()) {
                hitDataflow = true;
            }
        }
        return hitDataflow;
    }

    @Override
    public StoreDataflowRes overlayDataflow(StoreDataflowRes real) {
        if (real == null) {
            return null;
        }
        // 缓存内对象是共享引用, 叠加在拷贝上进行, 不得改写缓存值
        StoreDataflowRes res = TransferUtils.transfer(real, StoreDataflowRes::new);
        Map<StoreDisplayTypeEnum, Long> demoValues = demoValues();
        for (StoreDisplayTypeEnum type : StoreDisplayTypeEnum.listByTarget(StoreDisplayTarget.DATAFLOW)) {
            Long realValue = readDataflow(type, res);
            long display = (realValue == null ? 0L : realValue) + demoValues.getOrDefault(type, 0L);
            writeDataflow(type, res, display);
        }
        return res;
    }

    @Override
    public StoreOnchainSummaryRes overlayOnchain(StoreOnchainSummaryRes real) {
        if (real == null) {
            return null;
        }
        StoreOnchainSummaryRes res = TransferUtils.transfer(real, StoreOnchainSummaryRes::new);
        Map<StoreDisplayTypeEnum, Long> demoValues = demoValues();
        // 交易节点/可信存证同值叠加进上链卡片(与数据流卡片同一份演示配置)
        for (StoreDisplayTypeEnum type : StoreDisplayTypeEnum.listByTarget(StoreDisplayTarget.ONCHAIN)) {
            long demoValue = demoValues.getOrDefault(type, 0L);
            if (type == StoreDisplayTypeEnum.TRADE_NODES) {
                res.setTradeNodes(base(res.getTradeNodes()) + demoValue);
            } else if (type == StoreDisplayTypeEnum.TRUSTED_EVIDENCE) {
                res.setTrustedEvidence(base(res.getTrustedEvidence()) + demoValue);
            }
        }
        return res;
    }

    @Override
    public StoreHomeOverviewRes overlayOverview(StoreHomeOverviewRes real) {
        if (real == null) {
            return null;
        }
        StoreHomeOverviewRes res = TransferUtils.transfer(real, StoreHomeOverviewRes::new);
        // 嵌套两期指标各自深拷贝, 防拷贝后仍共享入参内部引用
        res.setCurrent(TransferUtils.transfer(real.getCurrent(), TradeMetrics::new));
        // 上期是上期真实值, 仅拷贝不叠加
        res.setPrevious(TransferUtils.transfer(real.getPrevious(), TradeMetrics::new));
        Map<StoreDisplayTypeEnum, Long> demoValues = demoValues();
        if (res.getCurrent() == null) {
            res.setCurrent(new TradeMetrics());
        }
        for (StoreDisplayTypeEnum type : StoreDisplayTypeEnum.listByTarget(StoreDisplayTarget.OVERVIEW)) {
            overlayMetric(res.getCurrent(), type, demoValues.getOrDefault(type, 0L));
        }
        return res;
    }

    @Override
    public List<DatasetSummaryRes> overlayDatasetSummary(List<DatasetSummaryRes> real) {
        if (real == null) {
            return null;
        }
        Map<DatasetTypeEnum, StoreDisplayTypeEnum> typeByDataset = DATASET_MAPPING.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getValue, Map.Entry::getKey));
        Map<StoreDisplayTypeEnum, Long> demoValues = demoValues();
        List<DatasetSummaryRes> res = new ArrayList<>(real.size());
        for (DatasetSummaryRes row : real) {
            if (row == null) {
                res.add(null);
                continue;
            }
            DatasetSummaryRes copy = TransferUtils.transfer(row, DatasetSummaryRes::new);
            StoreDisplayTypeEnum type = row.getDatasetType() == null ? null : typeByDataset.get(row.getDatasetType());
            if (type != null) {
                copy.setTotal(base(row.getTotal()) + demoValues.getOrDefault(type, 0L));
            }
            res.add(copy);
        }
        return res;
    }

    @Override
    public long displayValue(String typeCode) {
        if (typeCode == null) {
            return 0L;
        }
        return listStrategiesWithDefault().stream()
                .filter(item -> item.getTypeCode() != null && typeCode.equals(item.getTypeCode().getCode()))
                .findFirst()
                .map(item -> item.getDemoValue() == null ? 0L : item.getDemoValue())
                .orElse(0L);
    }

    /**
     * 指标编码到当前累计演示值的映射(缺配置 0 兜底)
     *
     * @return 指标演示值映射
     */
    private Map<StoreDisplayTypeEnum, Long> demoValues() {
        return listStrategiesWithDefault().stream()
                .collect(Collectors.toMap(StoreDisplayStrategyDTO::getTypeCode,
                        item -> item.getDemoValue() == null ? 0L : item.getDemoValue()));
    }

    /**
     * 数值 0 兜底
     *
     * @param value 数值, 可为 null
     * @return 非空数值
     */
    private long base(Long value) {
        return value == null ? 0L : value;
    }

    /**
     * 读数据流出参单指标真实值
     *
     * @param type 指标(须为 DATAFLOW 块或双落点项)
     * @param res  数据流出参
     * @return 真实值, 非 dataflow 指标返回 null
     */
    private Long readDataflow(StoreDisplayTypeEnum type, StoreDataflowRes res) {
        return switch (type) {
            case PAGE_EXPOSE -> res.getPageExpose();
            case PAGE_VIEW -> res.getPageView();
            case VISITOR_UV -> res.getVisitorCount();
            case GOODS_VISIT -> res.getGoodsVisit();
            case GOODS_COLLECT -> res.getGoodsCollect();
            case ADD_CART -> res.getAddToCart();
            case ORDER_PAY -> res.getOrderPayCount();
            case FULFILL_DELIVER -> res.getDeliverCount();
            case LOGISTICS_SIGNED -> res.getSignedCount();
            case SETTLE -> res.getSettleCount();
            case TRADE_NODES -> res.getTradeNodes();
            case TRUSTED_EVIDENCE -> res.getTrustedEvidence();
            default -> null;
        };
    }

    /**
     * 写数据流出参单指标展示值
     *
     * @param type  指标(须为 DATAFLOW 块或双落点项)
     * @param res   数据流出参
     * @param value 展示值
     */
    private void writeDataflow(StoreDisplayTypeEnum type, StoreDataflowRes res, long value) {
        switch (type) {
            case PAGE_EXPOSE -> res.setPageExpose(value);
            case PAGE_VIEW -> res.setPageView(value);
            case VISITOR_UV -> res.setVisitorCount(value);
            case GOODS_VISIT -> res.setGoodsVisit(value);
            case GOODS_COLLECT -> res.setGoodsCollect(value);
            case ADD_CART -> res.setAddToCart(value);
            case ORDER_PAY -> res.setOrderPayCount(value);
            case FULFILL_DELIVER -> res.setDeliverCount(value);
            case LOGISTICS_SIGNED -> res.setSignedCount(value);
            case SETTLE -> res.setSettleCount(value);
            case TRADE_NODES -> res.setTradeNodes(value);
            case TRUSTED_EVIDENCE -> res.setTrustedEvidence(value);
            default -> log.warn("非数据流块指标误入数据流叠加: {}", type);
        }
    }

    /**
     * 叠加单指标演示值到本期经营指标
     *
     * @param metrics 本期经营指标(已深拷贝)
     * @param type    指标(须为 OVERVIEW 块)
     * @param demo    演示值
     */
    private void overlayMetric(TradeMetrics metrics, StoreDisplayTypeEnum type, long demo) {
        switch (type) {
            case BUYER_COUNT -> metrics.setBuyerCount(baseInt(metrics.getBuyerCount()) + (int) demo);
            case NEW_BUYER_COUNT -> metrics.setNewBuyerCount(baseInt(metrics.getNewBuyerCount()) + (int) demo);
            case PAY_ORDER_COUNT -> metrics.setPayOrderCount(baseInt(metrics.getPayOrderCount()) + (int) demo);
            case REFUND_ORDER_COUNT -> metrics.setRefundOrderCount(baseInt(metrics.getRefundOrderCount()) + (int) demo);
            case PAY_AMOUNT -> metrics.setPayAmount(Money.of(cent(metrics.getPayAmount()) + demo));
            case REFUND_AMOUNT -> metrics.setRefundAmount(Money.of(cent(metrics.getRefundAmount()) + demo));
            case AVG_ORDER_AMOUNT -> metrics.setAvgOrderAmount(Money.of(cent(metrics.getAvgOrderAmount()) + demo));
            case REPURCHASE_RATE -> metrics.setRepurchaseRate(
                    (metrics.getRepurchaseRate() == null ? BigDecimal.ZERO : metrics.getRepurchaseRate())
                            .add(BigDecimal.valueOf(demo)));
            default -> log.warn("非经营总览块指标误入总览叠加: {}", type);
        }
    }

    /**
     * 整型 0 兜底
     *
     * @param value 整型值, 可为 null
     * @return 非空整型值
     */
    private int baseInt(Integer value) {
        return value == null ? 0 : value;
    }

    /**
     * 金额取分值(null/未设置按 0)
     *
     * @param money 金额, 可为 null
     * @return 分值
     */
    private long cent(Money money) {
        return money == null ? 0L : money.getCent();
    }
}
