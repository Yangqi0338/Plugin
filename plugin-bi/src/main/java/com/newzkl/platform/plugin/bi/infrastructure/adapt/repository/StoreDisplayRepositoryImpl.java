package com.newzkl.platform.plugin.bi.infrastructure.adapt.repository;

import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StoreDisplayRepository;
import com.newzkl.platform.plugin.bi.infrastructure.dao.BiStoreDisplayPaceDAO;
import com.newzkl.platform.plugin.bi.infrastructure.dao.BiStoreDisplayStoreDAO;
import com.newzkl.platform.plugin.bi.infrastructure.dao.BiStoreDisplayStrategyDAO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.display.BiStoreDisplayPaceDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.display.BiStoreDisplayStoreDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.display.BiStoreDisplayStrategyDO;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayPaceDTO;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStoreDTO;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStrategyDTO;
import com.newzkl.platform.plugin.bi.model.enums.StoreDisplayTypeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 门店展示配置仓储实现
 *
 * <p>策略 upsert 采用「先按唯一键查、命中更新否则插入」两段式(查改竞态由唯一索引兜底);
 * 节奏配置固定单行 id=1 读写, 防多行; 选中门店缓存为 Redis 键值(逗号拼接门店ID字符串,
 * 避免数值经序列化往返类型漂移), 增删门店由领域服务驱逐</p>
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class StoreDisplayRepositoryImpl implements StoreDisplayRepository {

    /** 选中门店缓存键(值为逗号拼接门店ID) */
    private static final String SELECTED_STORE_CACHE_KEY = "bi:store:display:selected";

    /** 节奏配置固定单行ID */
    private static final long PACE_ROW_ID = 1L;

    /** 节奏默认间隔秒数(无配置行时) */
    private static final int DEFAULT_INTERVAL_SECONDS = 3;

    /** 节奏默认每次累加个数(无配置行时) */
    private static final int DEFAULT_RANDOM_COUNT = 3;

    private final BiStoreDisplayStrategyDAO strategyDAO;
    private final BiStoreDisplayPaceDAO paceDAO;
    private final BiStoreDisplayStoreDAO storeDAO;

    @Override
    public List<StoreDisplayStrategyDTO> listStrategies() {
        // 排序在实现侧显式声明(接口契约), 与 DAO getLw 内置排序一致, 重复 ORDER BY 同列语义无害
        List<BiStoreDisplayStrategyDO> list = strategyDAO.selectList(
                strategyDAO.getLw().orderByAsc(BiStoreDisplayStrategyDO::getSort));
        return TransferUtils.transfers(list, this::toStrategyDTO);
    }

    @Override
    public void upsertStrategy(StoreDisplayStrategyDTO row) {
        BiStoreDisplayStrategyDO existing = strategyDAO.selectOne(
                strategyDAO.getLw().eq(BiStoreDisplayStrategyDO::getTypeCode, row.getTypeCode().name()));
        BiStoreDisplayStrategyDO entity = toStrategyDO(row);
        if (existing == null) {
            entity.preInsert();
            strategyDAO.insert(entity);
            return;
        }
        entity.setId(existing.getId());
        entity.preUpdate();
        strategyDAO.updateById(entity);
    }

    @Override
    public void updateDemoValue(String typeCode, long newDemoValue) {
        BiStoreDisplayStrategyDO entity = strategyDAO.selectOne(
                strategyDAO.getLw().eq(BiStoreDisplayStrategyDO::getTypeCode, typeCode));
        if (entity == null) {
            return;
        }
        BiStoreDisplayStrategyDO update = new BiStoreDisplayStrategyDO();
        update.setId(entity.getId());
        update.setDemoValue(newDemoValue);
        update.preUpdate();
        strategyDAO.updateById(update);
    }

    @Override
    public StoreDisplayPaceDTO getPace() {
        BiStoreDisplayPaceDO entity = paceDAO.selectById(PACE_ROW_ID);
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
        BiStoreDisplayPaceDO existing = paceDAO.selectById(PACE_ROW_ID);
        BiStoreDisplayPaceDO entity = toPaceDO(pace);
        if (existing == null) {
            entity.preInsert();
            // 固定单行 id=1, 防多行(先清后置, preInsert 会置空主键)
            entity.setId(PACE_ROW_ID);
            paceDAO.insert(entity);
            return;
        }
        entity.setId(PACE_ROW_ID);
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

    /**
     * 策略 DO 转 DTO
     *
     * @param entity 策略 DO, 可为 null
     * @return 策略 DTO, 入参 null 返回 null
     */
    private StoreDisplayStrategyDTO toStrategyDTO(BiStoreDisplayStrategyDO entity) {
        if (entity == null) {
            return null;
        }
        return StoreDisplayStrategyDTO.builder()
                .typeCode(StoreDisplayTypeEnum.ofCode(entity.getTypeCode()))
                .typeName(entity.getTypeName())
                .enabled(entity.getEnabled())
                .demoValue(entity.getDemoValue())
                .growthValue(entity.getGrowthValue())
                .sort(entity.getSort())
                .build();
    }

    /**
     * 策略 DTO 转 DO
     *
     * @param row 策略 DTO
     * @return 策略 DO
     */
    private BiStoreDisplayStrategyDO toStrategyDO(StoreDisplayStrategyDTO row) {
        BiStoreDisplayStrategyDO entity = new BiStoreDisplayStrategyDO();
        entity.setTypeCode(row.getTypeCode().name());
        entity.setTypeName(row.getTypeName());
        entity.setEnabled(row.getEnabled());
        entity.setDemoValue(row.getDemoValue());
        entity.setGrowthValue(row.getGrowthValue());
        entity.setSort(row.getSort());
        return entity;
    }

    /**
     * 节奏 DO 转 DTO
     *
     * @param entity 节奏 DO, 可为 null
     * @return 节奏 DTO, 入参 null 返回 null
     */
    private StoreDisplayPaceDTO toPaceDTO(BiStoreDisplayPaceDO entity) {
        if (entity == null) {
            return null;
        }
        return StoreDisplayPaceDTO.builder()
                .intervalSeconds(entity.getIntervalSeconds())
                .randomCount(entity.getRandomCount())
                .build();
    }

    /**
     * 节奏 DTO 转 DO
     *
     * @param pace 节奏 DTO
     * @return 节奏 DO
     */
    private BiStoreDisplayPaceDO toPaceDO(StoreDisplayPaceDTO pace) {
        BiStoreDisplayPaceDO entity = new BiStoreDisplayPaceDO();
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
