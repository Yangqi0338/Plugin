package com.newzkl.platform.plugin.bi.infrastructure.adapt.repository;

import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.HomePageRepository;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StoreDisplayRepository;
import com.newzkl.platform.plugin.bi.infrastructure.dao.BiGrowthPaceConfigDAO;
import com.newzkl.platform.plugin.bi.infrastructure.dao.BiGrowthStrategyDAO;
import com.newzkl.platform.plugin.bi.infrastructure.dao.BiStoreDisplayStoreDAO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.display.BiStoreDisplayStoreDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.growth.BiGrowthPaceConfigDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.growth.BiGrowthStrategyDO;
import com.newzkl.platform.plugin.bi.model.dto.HomePageBlockConfigDTO;
import com.newzkl.platform.plugin.bi.model.dto.HomePageRateConfigDTO;
import com.newzkl.platform.plugin.bi.model.dto.HomePageStrategyDTO;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayPaceDTO;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStoreDTO;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStrategyDTO;
import com.newzkl.platform.plugin.bi.model.enums.GrowthSceneEnum;
import com.newzkl.platform.plugin.bi.model.enums.HomePageTypeEnum;
import com.newzkl.platform.plugin.bi.model.enums.StoreDisplayTypeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * BI 演示数据增长配置仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class GrowthConfigRepositoryImpl implements HomePageRepository, StoreDisplayRepository {

    /** 确认率区间配置键(持久存储, 值为 minRate,maxRate 逗号拼接) */
    private static final String RATE_CONFIG_KEY = "bi:blockchain:rate:config";

    /** 确认率今日值缓存键(0 点过期) */
    private static final String RATE_TODAY_KEY = "bi:blockchain:rate:today";

    /** 选中门店缓存键(值为逗号拼接门店ID) */
    private static final String SELECTED_STORE_CACHE_KEY = "bi:store:display:selected";

    /** 门店展示场景节奏范围编码(全局单行) */
    private static final String PACE_SCOPE_GLOBAL = "GLOBAL";

    /** 节奏默认间隔秒数(无配置行时) */
    private static final int DEFAULT_INTERVAL_SECONDS = 3;

    /** 节奏默认每次累加个数(无配置行时) */
    private static final int DEFAULT_RANDOM_COUNT = 3;

    private final BiGrowthStrategyDAO strategyDAO;
    private final BiGrowthPaceConfigDAO paceDAO;
    private final BiStoreDisplayStoreDAO storeDAO;

    // ==================== HomePageRepository: 知链首页策略(scene=BLOCKCHAIN_HOME) ====================

    @Override
    public List<HomePageStrategyDTO> listStrategies() {
        List<BiGrowthStrategyDO> list = strategyDAO.selectList(strategyDAO.getLw(GrowthSceneEnum.BLOCKCHAIN_HOME));
        return TransferUtils.transfers(list, this::toHomeStrategyDTO);
    }

    @Override
    public HomePageStrategyDTO getStrategy(String typeCode) {
        BiGrowthStrategyDO entity = strategyDAO.selectOne(strategyDAO.getLw(GrowthSceneEnum.BLOCKCHAIN_HOME)
                .eq(BiGrowthStrategyDO::getTypeCode, typeCode));
        return toHomeStrategyDTO(entity);
    }

    @Override
    public void upsertStrategy(HomePageStrategyDTO strategy) {
        BiGrowthStrategyDO existing = strategyDAO.selectOne(strategyDAO.getLw(GrowthSceneEnum.BLOCKCHAIN_HOME)
                .eq(BiGrowthStrategyDO::getTypeCode, strategy.getTypeCode().name()));
        BiGrowthStrategyDO entity = toHomeStrategyDO(strategy);
        upsertStrategyRow(existing, entity);
    }

    @Override
    public void updateDemoValue(String typeCode, Long demoValue) {
        BiGrowthStrategyDO entity = strategyDAO.selectOne(strategyDAO.getLw(GrowthSceneEnum.BLOCKCHAIN_HOME)
                .eq(BiGrowthStrategyDO::getTypeCode, typeCode));
        if (entity == null) {
            return;
        }
        BiGrowthStrategyDO update = new BiGrowthStrategyDO();
        update.setId(entity.getId());
        update.setDemoValue(demoValue);
        update.preUpdate();
        strategyDAO.updateById(update);
    }

    @Override
    public List<HomePageBlockConfigDTO> listBlockConfigs() {
        List<BiGrowthPaceConfigDO> list = paceDAO.selectList(paceDAO.getLw(GrowthSceneEnum.BLOCKCHAIN_HOME, null));
        return TransferUtils.transfers(list, this::toBlockConfigDTO);
    }

    @Override
    public void upsertBlockConfig(HomePageBlockConfigDTO blockConfig) {
        BiGrowthPaceConfigDO existing = paceRow(GrowthSceneEnum.BLOCKCHAIN_HOME, blockConfig.getBlock());
        BiGrowthPaceConfigDO entity = toBlockConfigDO(blockConfig);
        if (existing == null) {
            entity.preInsert();
            paceDAO.insert(entity);
            return;
        }
        entity.setId(existing.getId());
        entity.preUpdate();
        paceDAO.updateById(entity);
    }

    @Override
    public HomePageRateConfigDTO getRateConfig() {
        String config = RedisUtil.get(RATE_CONFIG_KEY);
        if (config == null) {
            return null;
        }
        String[] rates = config.split(",");
        return HomePageRateConfigDTO.builder()
                .minRate(new BigDecimal(rates[0]))
                .maxRate(new BigDecimal(rates[1]))
                .build();
    }

    @Override
    public void saveRateConfig(HomePageRateConfigDTO rateConfig) {
        // BigDecimal 经 JSON 序列化读回类型不保真, 存字符串自解析
        RedisUtil.set(RATE_CONFIG_KEY,
                rateConfig.getMinRate().toPlainString() + "," + rateConfig.getMaxRate().toPlainString());
    }

    @Override
    public BigDecimal getTodayRate() {
        String rate = RedisUtil.get(RATE_TODAY_KEY);
        return rate == null ? null : new BigDecimal(rate);
    }

    @Override
    public void saveTodayRate(BigDecimal rate, long ttlSeconds) {
        RedisUtil.set(RATE_TODAY_KEY, rate.toPlainString(), ttlSeconds);
    }

    @Override
    public void deleteTodayRate() {
        RedisUtil.del(RATE_TODAY_KEY);
    }

    // ==================== StoreDisplayRepository: 门店展示策略/节奏(scene=STORE_DISPLAY) ====================

    @Override
    public List<StoreDisplayStrategyDTO> listStoreStrategies() {
        List<BiGrowthStrategyDO> list = strategyDAO.selectList(strategyDAO.getLw(GrowthSceneEnum.STORE_DISPLAY));
        return TransferUtils.transfers(list, this::toStoreStrategyDTO);
    }

    @Override
    public void upsertStrategy(StoreDisplayStrategyDTO row) {
        BiGrowthStrategyDO existing = strategyDAO.selectOne(strategyDAO.getLw(GrowthSceneEnum.STORE_DISPLAY)
                .eq(BiGrowthStrategyDO::getTypeCode, row.getTypeCode().name()));
        BiGrowthStrategyDO entity = toStoreStrategyDO(row);
        upsertStrategyRow(existing, entity);
    }

    @Override
    public void updateStoreDemoValue(String typeCode, long newDemoValue) {
        BiGrowthStrategyDO entity = strategyDAO.selectOne(strategyDAO.getLw(GrowthSceneEnum.STORE_DISPLAY)
                .eq(BiGrowthStrategyDO::getTypeCode, typeCode));
        if (entity == null) {
            return;
        }
        BiGrowthStrategyDO update = new BiGrowthStrategyDO();
        update.setId(entity.getId());
        update.setDemoValue(newDemoValue);
        update.preUpdate();
        strategyDAO.updateById(update);
    }

    @Override
    public StoreDisplayPaceDTO getPace() {
        BiGrowthPaceConfigDO entity = paceRow(GrowthSceneEnum.STORE_DISPLAY, PACE_SCOPE_GLOBAL);
        if (entity == null) {
            // 无行返回默认节奏 3 秒/3 个, 调度侧可直接消费
            return StoreDisplayPaceDTO.builder()
                    .intervalSeconds(DEFAULT_INTERVAL_SECONDS)
                    .randomCount(DEFAULT_RANDOM_COUNT)
                    .build();
        }
        return toPaceDTO(entity);
    }

    @Override
    public void upsertPace(StoreDisplayPaceDTO pace) {
        BiGrowthPaceConfigDO existing = paceRow(GrowthSceneEnum.STORE_DISPLAY, PACE_SCOPE_GLOBAL);
        BiGrowthPaceConfigDO entity = toStorePaceDO(pace);
        if (existing == null) {
            entity.preInsert();
            paceDAO.insert(entity);
            return;
        }
        entity.setId(existing.getId());
        entity.preUpdate();
        paceDAO.updateById(entity);
    }

    @Override
    public List<StoreDisplayStoreDTO> listStores() {
        List<BiStoreDisplayStoreDO> list = storeDAO.selectList(
                storeDAO.getLw().orderByAsc(BiStoreDisplayStoreDO::getStoreId));
        return TransferUtils.transfers(list, this::toStoreDTO);
    }

    @Override
    public void insertStore(StoreDisplayStoreDTO store) {
        BiStoreDisplayStoreDO entity = toStoreDO(store);
        entity.preInsert();
        storeDAO.insert(entity);
    }

    @Override
    public void deleteStore(Long storeId) {
        storeDAO.delete(storeDAO.getLw().eq(BiStoreDisplayStoreDO::getStoreId, storeId));
    }

    @Override
    public Set<Long> getSelectedStoreCache() {
        String raw = RedisUtil.get(SELECTED_STORE_CACHE_KEY);
        if (raw == null) {
            return null;
        }
        if (raw.isBlank()) {
            return new HashSet<>();
        }
        return Arrays.stream(raw.split(","))
                .filter(item -> !item.isBlank())
                .map(Long::valueOf)
                .collect(Collectors.toSet());
    }

    @Override
    public void saveSelectedStoreCache(Set<Long> storeIds) {
        RedisUtil.set(SELECTED_STORE_CACHE_KEY,
                storeIds == null ? "" : storeIds.stream().map(String::valueOf).collect(Collectors.joining(",")));
    }

    @Override
    public void deleteSelectedStoreCache() {
        RedisUtil.del(SELECTED_STORE_CACHE_KEY);
    }

    // ==================== 私有: 行定位与转换 ====================

    /**
     * 策略行两段式 upsert(命中更新否则插入, 先查后写竞态由唯一索引兜底)
     *
     * @param existing 按唯一键预查的存量行, 可为 null
     * @param entity   待写实体(已带场景与编码)
     */
    private void upsertStrategyRow(BiGrowthStrategyDO existing, BiGrowthStrategyDO entity) {
        if (existing == null) {
            entity.preInsert();
            strategyDAO.insert(entity);
            return;
        }
        entity.setId(existing.getId());
        entity.preUpdate();
        strategyDAO.updateById(entity);
    }

    /**
     * 节奏行按场景+范围定位
     *
     * @param scene 增长配置场景
     * @param scope 范围编码
     * @return 节奏行, 无行返回 null
     */
    private BiGrowthPaceConfigDO paceRow(GrowthSceneEnum scene, String scope) {
        return paceDAO.selectOne(paceDAO.getLw(scene, scope));
    }

    /**
     * 知链策略项 DO 转 DTO
     *
     * @param entity 策略项 DO, 可为 null
     * @return 策略项 DTO, 入参 null 返回 null
     */
    private HomePageStrategyDTO toHomeStrategyDTO(BiGrowthStrategyDO entity) {
        if (entity == null) {
            return null;
        }
        return HomePageStrategyDTO.builder()
                .typeCode(HomePageTypeEnum.getByCode(entity.getTypeCode()))
                .enabled(entity.getEnabled())
                .demoValue(entity.getDemoValue())
                .growthValue(entity.getGrowthValue())
                .sort(entity.getSort())
                .build();
    }

    /**
     * 知链策略项 DTO 转 DO
     *
     * @param strategy 策略项 DTO
     * @return 策略项 DO
     */
    private BiGrowthStrategyDO toHomeStrategyDO(HomePageStrategyDTO strategy) {
        BiGrowthStrategyDO entity = new BiGrowthStrategyDO();
        entity.setScene(GrowthSceneEnum.BLOCKCHAIN_HOME);
        entity.setTypeCode(strategy.getTypeCode().name());
        entity.setEnabled(strategy.getEnabled());
        entity.setDemoValue(strategy.getDemoValue());
        entity.setGrowthValue(strategy.getGrowthValue());
        entity.setSort(strategy.getSort());
        return entity;
    }

    /**
     * 门店指标策略 DO 转 DTO
     *
     * @param entity 指标策略 DO, 可为 null
     * @return 指标策略 DTO, 入参 null 返回 null
     */
    private StoreDisplayStrategyDTO toStoreStrategyDTO(BiGrowthStrategyDO entity) {
        if (entity == null) {
            return null;
        }
        return StoreDisplayStrategyDTO.builder()
                .typeCode(StoreDisplayTypeEnum.ofCode(entity.getTypeCode()))
                .enabled(entity.getEnabled())
                .demoValue(entity.getDemoValue())
                .growthValue(entity.getGrowthValue())
                .sort(entity.getSort())
                .build();
    }

    /**
     * 门店指标策略 DTO 转 DO
     *
     * @param row 指标策略 DTO
     * @return 指标策略 DO
     */
    private BiGrowthStrategyDO toStoreStrategyDO(StoreDisplayStrategyDTO row) {
        BiGrowthStrategyDO entity = new BiGrowthStrategyDO();
        entity.setScene(GrowthSceneEnum.STORE_DISPLAY);
        entity.setTypeCode(row.getTypeCode().name());
        entity.setEnabled(row.getEnabled());
        entity.setDemoValue(row.getDemoValue());
        entity.setGrowthValue(row.getGrowthValue());
        entity.setSort(row.getSort());
        return entity;
    }

    /**
     * 知链块配置 DO 转 DTO(scope 列即块存储码)
     *
     * @param entity 块配置 DO, 可为 null
     * @return 块配置 DTO, 入参 null 返回 null
     */
    private HomePageBlockConfigDTO toBlockConfigDTO(BiGrowthPaceConfigDO entity) {
        if (entity == null) {
            return null;
        }
        return HomePageBlockConfigDTO.builder()
                .block(entity.getScope())
                .intervalSeconds(entity.getIntervalSeconds())
                .randomCount(entity.getRandomCount())
                .build();
    }

    /**
     * 知链块配置 DTO 转 DO
     *
     * @param blockConfig 块配置 DTO
     * @return 块配置 DO
     */
    private BiGrowthPaceConfigDO toBlockConfigDO(HomePageBlockConfigDTO blockConfig) {
        BiGrowthPaceConfigDO entity = new BiGrowthPaceConfigDO();
        entity.setScene(GrowthSceneEnum.BLOCKCHAIN_HOME);
        entity.setScope(blockConfig.getBlock());
        entity.setIntervalSeconds(blockConfig.getIntervalSeconds());
        entity.setRandomCount(blockConfig.getRandomCount());
        return entity;
    }

    /**
     * 门店节奏 DO 转 DTO
     *
     * @param entity 节奏 DO, 可为 null
     * @return 节奏 DTO, 入参 null 返回 null
     */
    private StoreDisplayPaceDTO toPaceDTO(BiGrowthPaceConfigDO entity) {
        if (entity == null) {
            return null;
        }
        return StoreDisplayPaceDTO.builder()
                .intervalSeconds(entity.getIntervalSeconds())
                .randomCount(entity.getRandomCount())
                .build();
    }

    /**
     * 门店节奏 DTO 转 DO
     *
     * @param pace 节奏 DTO
     * @return 节奏 DO
     */
    private BiGrowthPaceConfigDO toStorePaceDO(StoreDisplayPaceDTO pace) {
        BiGrowthPaceConfigDO entity = new BiGrowthPaceConfigDO();
        entity.setScene(GrowthSceneEnum.STORE_DISPLAY);
        entity.setScope(PACE_SCOPE_GLOBAL);
        entity.setIntervalSeconds(pace.getIntervalSeconds());
        entity.setRandomCount(pace.getRandomCount());
        return entity;
    }

    /**
     * 选中门店 DO 转 DTO
     *
     * @param entity 选中门店 DO, 可为 null
     * @return 选中门店 DTO, 入参 null 返回 null
     */
    private StoreDisplayStoreDTO toStoreDTO(BiStoreDisplayStoreDO entity) {
        if (entity == null) {
            return null;
        }
        return StoreDisplayStoreDTO.builder()
                .storeId(entity.getStoreId())
                .storeName(entity.getStoreName())
                .build();
    }

    /**
     * 选中门店 DTO 转 DO
     *
     * @param store 选中门店 DTO
     * @return 选中门店 DO
     */
    private BiStoreDisplayStoreDO toStoreDO(StoreDisplayStoreDTO store) {
        BiStoreDisplayStoreDO entity = new BiStoreDisplayStoreDO();
        entity.setStoreId(store.getStoreId());
        entity.setStoreName(store.getStoreName());
        return entity;
    }
}
