package com.newzkl.platform.plugin.bi.application.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.bi.application.service.StoreDisplayConfigService;
import com.newzkl.platform.plugin.bi.domain.adapt.api.StoreContextApi;
import com.newzkl.platform.plugin.bi.domain.service.DatasetStatDomain;
import com.newzkl.platform.plugin.bi.domain.service.StoreDisplayDomain;
import com.newzkl.platform.plugin.bi.domain.service.StoreStatDomain;
import com.newzkl.platform.plugin.bi.model.dto.StoreBrief;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayPaceDTO;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStoreDTO;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStrategyDTO;
import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import com.newzkl.platform.plugin.bi.model.enums.StoreDisplayTypeEnum;
import com.newzkl.platform.plugin.bi.model.query.StoreSelectableQuery;
import com.newzkl.platform.plugin.bi.model.req.store.StoreDisplayConfigSaveReq;
import com.newzkl.platform.plugin.bi.model.req.store.StoreDisplayStoreAddReq;
import com.newzkl.platform.plugin.bi.model.req.store.StoreDisplayStoreRemoveReq;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDataflowRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDisplayConfigRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeOverviewRes.TradeMetrics;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 门店展示配置应用编排实现
 *
 * <p>展示数据值 = 真实 + 演示 在本层合成: 真实值按指标编码映射到现有聚合出站口
 * (数据流/经营总览/数据集概要), 对全部选中门店聚合累加, 缺失按 0 兜底;
 * 真实聚合复用 {@link StoreStatDomain}/{@link DatasetStatDomain} 现有出站口, 不新建平行聚合链路</p>
 *
 * @author noah
 */
@Service("BIStoreDisplayConfigService")
@RequiredArgsConstructor
public class StoreDisplayConfigServiceImpl implements StoreDisplayConfigService {

    private static final long DEFAULT_PAGE_NUM = 1L;
    private static final long DEFAULT_PAGE_SIZE = 10L;

    /** DATASET 块指标到数据集类型的映射 (与领域层 datasetType 匹配口径一致) */
    private static final Map<StoreDisplayTypeEnum, DatasetTypeEnum> DATASET_TYPE_MAPPING = Map.of(
            StoreDisplayTypeEnum.DATASET_MEMBER, DatasetTypeEnum.MEMBER,
            StoreDisplayTypeEnum.DATASET_GOODS, DatasetTypeEnum.GOODS,
            StoreDisplayTypeEnum.DATASET_ORDER, DatasetTypeEnum.ORDER,
            StoreDisplayTypeEnum.DATASET_FULFILLMENT, DatasetTypeEnum.FULFILLMENT,
            StoreDisplayTypeEnum.DATASET_CONSUMPTION, DatasetTypeEnum.CONSUMPTION,
            StoreDisplayTypeEnum.DATASET_BEHAVIOR, DatasetTypeEnum.BEHAVIOR);

    private final StoreDisplayDomain storeDisplayDomain;
    private final StoreStatDomain storeStatDomain;
    private final DatasetStatDomain datasetStatDomain;
    private final StoreContextApi storeContextApi;

    @Override
    public StoreDisplayConfigRes config() {
        Map<StoreDisplayTypeEnum, Long> realValues = realValues();
        StoreDisplayConfigRes res = new StoreDisplayConfigRes();
        List<StoreDisplayConfigRes.ItemRes> items = new ArrayList<>(StoreDisplayTypeEnum.values().length);
        for (StoreDisplayStrategyDTO strategy : storeDisplayDomain.listStrategiesWithDefault()) {
            StoreDisplayConfigRes.ItemRes item = new StoreDisplayConfigRes.ItemRes();
            item.setTypeCode(strategy.getTypeCode());
            item.setTypeName(strategy.getTypeCode().getDesc());
            item.setEnabled(strategy.getEnabled());
            item.setDemoValue(strategy.getDemoValue());
            item.setGrowthValue(strategy.getGrowthValue());
            long real = realValues.getOrDefault(strategy.getTypeCode(), 0L);
            long demo = strategy.getDemoValue() == null ? 0L : strategy.getDemoValue();
            item.setDisplayValue(real + demo);
            items.add(item);
        }
        res.setStrategies(items);
        res.setPace(toPaceRes(storeDisplayDomain.getPace()));
        return res;
    }

    @Override
    public void saveConfig(StoreDisplayConfigSaveReq req) {
        StoreDisplayConfigSaveReq.PaceUpdate pace = req.getPace();
        ThrowsException.isTrue(pace == null || pace.getIntervalSeconds() == null || pace.getIntervalSeconds() < 1,
                BaseErrorCode.PARAM, "触发间隔秒数至少为 1");
        ThrowsException.isTrue(pace == null || pace.getRandomCount() == null || pace.getRandomCount() < 1,
                BaseErrorCode.PARAM, "每次随机累加的数据指标个数至少为 1");
        for (StoreDisplayConfigSaveReq.StrategyUpdate item : req.getStrategies()) {
            ThrowsException.isTrue(item.getGrowthValue() == null || item.getGrowthValue() < 0,
                    BaseErrorCode.PARAM, "增长数据值不能为负数");
        }
        List<StoreDisplayStrategyDTO> strategies = req.getStrategies().stream()
                .map(item -> StoreDisplayStrategyDTO.builder()
                        .typeCode(item.getTypeCode())
                        .typeName(item.getTypeCode().getDesc())
                        .enabled(item.getEnabled())
                        .demoValue(item.getDemoValue())
                        .growthValue(item.getGrowthValue())
                        .sort(item.getTypeCode().ordinal())
                        .build())
                .toList();
        storeDisplayDomain.saveStrategies(strategies);
        storeDisplayDomain.savePace(StoreDisplayPaceDTO.builder()
                .intervalSeconds(pace.getIntervalSeconds())
                .randomCount(pace.getRandomCount())
                .build());
        // 保存后不推送: 仅累加任务抽中 dataflow 类指标时才触发推送 (task_plan 决策 5/06)
    }

    @Override
    public List<StoreDisplayStoreDTO> listSelectedStores() {
        return storeDisplayDomain.listSelectedStores();
    }

    @Override
    public void addStore(StoreDisplayStoreAddReq req) {
        // 查重在本层做: 已选中门店重复添加幂等返回成功
        boolean selected = storeDisplayDomain.listSelectedStores().stream()
                .anyMatch(store -> req.getStoreId().equals(store.getStoreId()));
        if (selected) {
            return;
        }
        storeDisplayDomain.addStore(StoreDisplayStoreDTO.builder()
                .storeId(req.getStoreId())
                .storeName(req.getStoreName())
                .build());
    }

    @Override
    public void removeStore(StoreDisplayStoreRemoveReq req) {
        storeDisplayDomain.removeStore(req.getStoreId());
    }

    @Override
    public Page<StoreDisplayStoreDTO> selectableStores(StoreSelectableQuery query) {
        long pageNum = query.getPageNum() == null || query.getPageNum() < 1 ? DEFAULT_PAGE_NUM : query.getPageNum();
        long pageSize = query.getPageSize() == null || query.getPageSize() < 1 ? DEFAULT_PAGE_SIZE : query.getPageSize();
        Page<StoreBrief> page = storeContextApi.pageStores(query.getName(), pageNum, pageSize);
        Set<Long> selectedIds = storeDisplayDomain.listSelectedStores().stream()
                .map(StoreDisplayStoreDTO::getStoreId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        List<StoreDisplayStoreDTO> records = page.getRecords().stream()
                .filter(store -> store.getStoreId() != null && !selectedIds.contains(store.getStoreId()))
                .map(store -> StoreDisplayStoreDTO.builder()
                        .storeId(store.getStoreId())
                        .storeName(store.getStoreName())
                        .build())
                .toList();
        Page<StoreDisplayStoreDTO> res = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        res.setRecords(records);
        return res;
    }

    // ==================== 真实值聚合 ====================

    /**
     * 各指标真实值聚合 (全部选中门店累加, 缺失 0 兜底)
     *
     * <p>真实值来源复用现有聚合出站口: 数据流块(含上链双落点)取门店经营数据流,
     * OVERVIEW 块取经营总览本期, DATASET 块取数据集概要; 无选中门店返回全空映射</p>
     *
     * @return 指标编码到真实值的映射
     */
    private Map<StoreDisplayTypeEnum, Long> realValues() {
        Map<StoreDisplayTypeEnum, Long> real = new EnumMap<>(StoreDisplayTypeEnum.class);
        for (StoreDisplayStoreDTO store : storeDisplayDomain.listSelectedStores()) {
            if (store == null || store.getStoreId() == null) {
                continue;
            }
            // 门店归属渠道商账号: 上链 2 项与数据集按 user_id 数据隔离
            Long channelId = storeContextApi.channelId(store.getStoreId());
            accumulateDataflow(real, channelId, store.getStoreId());
            accumulateOverview(real, store.getStoreId());
            accumulateDataset(real, channelId, store.getStoreId());
        }
        return real;
    }

    /**
     * 累加单店数据流块真实值
     *
     * @param real      真实值聚合映射
     * @param channelId 门店归属渠道商账号, 可为 null (上链 2 项按 0 计)
     * @param storeId   门店ID
     */
    private void accumulateDataflow(Map<StoreDisplayTypeEnum, Long> real, Long channelId, Long storeId) {
        StoreDataflowRes dataflow = storeStatDomain.dataflow(channelId, storeId);
        if (dataflow == null) {
            return;
        }
        for (StoreDisplayTypeEnum type : StoreDisplayTypeEnum.values()) {
            if (type.getTarget() != StoreDisplayTypeEnum.StoreDisplayTarget.DATAFLOW
                    && !type.isApplyToDataflowToo()) {
                continue;
            }
            real.merge(type, readDataflow(dataflow, type), Long::sum);
        }
    }

    /**
     * 累加单店经营总览块真实值 (取本期)
     *
     * @param real    真实值聚合映射
     * @param storeId 门店ID
     */
    private void accumulateOverview(Map<StoreDisplayTypeEnum, Long> real, Long storeId) {
        StoreHomeOverviewRes overview = storeStatDomain.overview(storeId);
        if (overview == null || overview.getCurrent() == null) {
            return;
        }
        for (StoreDisplayTypeEnum type : StoreDisplayTypeEnum.listByTarget(
                StoreDisplayTypeEnum.StoreDisplayTarget.OVERVIEW)) {
            real.merge(type, readOverview(overview.getCurrent(), type), Long::sum);
        }
    }

    /**
     * 累加单店数据集块真实值
     *
     * <p>数据集按渠道商账号隔离, 归属账号缺失时真实值按 0 计</p>
     *
     * @param real      真实值聚合映射
     * @param channelId 门店归属渠道商账号, 可为 null
     * @param storeId   门店ID
     */
    private void accumulateDataset(Map<StoreDisplayTypeEnum, Long> real, Long channelId, Long storeId) {
        if (channelId == null) {
            return;
        }
        Map<DatasetTypeEnum, Long> totalByType = datasetStatDomain.summary(channelId, storeId).stream()
                .filter(row -> row != null && row.getDatasetType() != null)
                .collect(Collectors.toMap(DatasetSummaryRes::getDatasetType,
                        row -> row.getTotal() == null ? 0L : row.getTotal(), Long::sum));
        for (Map.Entry<StoreDisplayTypeEnum, DatasetTypeEnum> entry : DATASET_TYPE_MAPPING.entrySet()) {
            Long total = totalByType.get(entry.getValue());
            if (total != null) {
                real.merge(entry.getKey(), total, Long::sum);
            }
        }
    }

    /**
     * 读数据流出参单指标真实值 (null 按 0)
     *
     * @param res  数据流出参
     * @param type 指标 (须为数据流块或双落点项)
     * @return 真实值
     */
    private long readDataflow(StoreDataflowRes res, StoreDisplayTypeEnum type) {
        return switch (type) {
            case PAGE_EXPOSE -> base(res.getPageExpose());
            case PAGE_VIEW -> base(res.getPageView());
            case VISITOR_UV -> base(res.getVisitorCount());
            case GOODS_VISIT -> base(res.getGoodsVisit());
            case GOODS_COLLECT -> base(res.getGoodsCollect());
            case ADD_CART -> base(res.getAddToCart());
            case ORDER_PAY -> base(res.getOrderPayCount());
            case FULFILL_DELIVER -> base(res.getDeliverCount());
            case LOGISTICS_SIGNED -> base(res.getSignedCount());
            case SETTLE -> base(res.getSettleCount());
            case TRADE_NODES -> base(res.getTradeNodes());
            case TRUSTED_EVIDENCE -> base(res.getTrustedEvidence());
            default -> 0L;
        };
    }

    /**
     * 读经营总览本期单指标真实值 (null 按 0)
     *
     * <p>金额取分值, 复购率取百分数整数位 (演示值为整数累加, 展示数值口径为整数)</p>
     *
     * @param metrics 本期经营指标
     * @param type    指标 (须为经营总览块)
     * @return 真实值
     */
    private long readOverview(TradeMetrics metrics, StoreDisplayTypeEnum type) {
        return switch (type) {
            case BUYER_COUNT -> baseInt(metrics.getBuyerCount());
            case NEW_BUYER_COUNT -> baseInt(metrics.getNewBuyerCount());
            case PAY_ORDER_COUNT -> baseInt(metrics.getPayOrderCount());
            case PAY_AMOUNT -> cent(metrics.getPayAmount());
            case REFUND_AMOUNT -> cent(metrics.getRefundAmount());
            case REFUND_ORDER_COUNT -> baseInt(metrics.getRefundOrderCount());
            case AVG_ORDER_AMOUNT -> cent(metrics.getAvgOrderAmount());
            case REPURCHASE_RATE -> metrics.getRepurchaseRate() == null
                    ? 0L : metrics.getRepurchaseRate().longValue();
            default -> 0L;
        };
    }

    /**
     * 节奏配置 DTO 转出参 (null 转空壳)
     *
     * @param pace 节奏配置 DTO, 可为 null
     * @return 节奏出参
     */
    private StoreDisplayConfigRes.PaceRes toPaceRes(StoreDisplayPaceDTO pace) {
        StoreDisplayConfigRes.PaceRes paceRes = new StoreDisplayConfigRes.PaceRes();
        if (pace != null) {
            paceRes.setIntervalSeconds(pace.getIntervalSeconds());
            paceRes.setRandomCount(pace.getRandomCount());
        }
        return paceRes;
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
     * 整型 0 兜底
     *
     * @param value 整型值, 可为 null
     * @return 非空整型值
     */
    private long baseInt(Integer value) {
        return value == null ? 0L : value;
    }

    /**
     * 金额取分值 (null 按 0)
     *
     * @param money 金额, 可为 null
     * @return 分值
     */
    private long cent(Money money) {
        return money == null ? 0L : money.getCent();
    }
}
