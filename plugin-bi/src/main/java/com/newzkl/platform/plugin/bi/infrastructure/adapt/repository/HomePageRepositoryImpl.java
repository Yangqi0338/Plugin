package com.newzkl.platform.plugin.bi.infrastructure.adapt.repository;

import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.HomePageRepository;
import com.newzkl.platform.plugin.bi.infrastructure.dao.BiBlockchainHomePageBlockConfigDAO;
import com.newzkl.platform.plugin.bi.infrastructure.dao.BiBlockchainHomePageStrategyDAO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.home.BiBlockchainHomePageBlockConfigDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.home.BiBlockchainHomePageStrategyDO;
import com.newzkl.platform.plugin.bi.model.dto.HomePageBlockConfigDTO;
import com.newzkl.platform.plugin.bi.model.dto.HomePageRateConfigDTO;
import com.newzkl.platform.plugin.bi.model.dto.HomePageStrategyDTO;
import com.newzkl.platform.plugin.bi.model.enums.HomePageTypeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

/**
 * 知链数据展示策略仓储实现
 *
 * <p>单行 upsert 采用「先按唯一键查、命中更新否则插入」两段式,
 * 策略/块配置表无并发写热点, 查改竞态由唯一索引兜底;
 * 确认率配置为 Redis 键值(区间持久, 今日值 0 点过期), 无建表必要</p>
 */
@Repository
@RequiredArgsConstructor
public class HomePageRepositoryImpl implements HomePageRepository {

    /** 确认率区间配置键(持久存储, 值为 minRate,maxRate 逗号拼接) */
    private static final String RATE_CONFIG_KEY = "bi:blockchain:rate:config";

    /** 确认率今日值缓存键(0 点过期) */
    private static final String RATE_TODAY_KEY = "bi:blockchain:rate:today";

    private final BiBlockchainHomePageStrategyDAO strategyDAO;
    private final BiBlockchainHomePageBlockConfigDAO blockConfigDAO;

    @Override
    public List<HomePageStrategyDTO> listStrategies() {
        List<BiBlockchainHomePageStrategyDO> list = strategyDAO.selectList(strategyDAO.getLw());
        return TransferUtils.transfers(list, this::toStrategyDTO);
    }

    @Override
    public HomePageStrategyDTO getStrategy(String typeCode) {
        BiBlockchainHomePageStrategyDO entity = strategyDAO.selectOne(strategyDAO.getLw().eq(BiBlockchainHomePageStrategyDO::getTypeCode, typeCode));
        return toStrategyDTO(entity);
    }

    @Override
    public void upsertStrategy(HomePageStrategyDTO strategy) {
        BiBlockchainHomePageStrategyDO existing = strategyDAO.selectOne(
                strategyDAO.getLw().eq(BiBlockchainHomePageStrategyDO::getTypeCode, strategy.getTypeCode().name()));
        BiBlockchainHomePageStrategyDO entity = toStrategyDO(strategy);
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
    public void updateDemoValue(String typeCode, Long demoValue) {
        BiBlockchainHomePageStrategyDO entity = strategyDAO.selectOne(
                strategyDAO.getLw().eq(BiBlockchainHomePageStrategyDO::getTypeCode, typeCode));
        if (entity == null) {
            return;
        }
        BiBlockchainHomePageStrategyDO update = new BiBlockchainHomePageStrategyDO();
        update.setId(entity.getId());
        update.setDemoValue(demoValue);
        update.preUpdate();
        strategyDAO.updateById(update);
    }

    @Override
    public List<HomePageBlockConfigDTO> listBlockConfigs() {
        List<BiBlockchainHomePageBlockConfigDO> list = blockConfigDAO.selectList(blockConfigDAO.getLw(null));
        return TransferUtils.transfers(list, this::toBlockConfigDTO);
    }

    @Override
    public void upsertBlockConfig(HomePageBlockConfigDTO blockConfig) {
        BiBlockchainHomePageBlockConfigDO existing = blockConfigDAO.selectOne(
                blockConfigDAO.getLw(blockConfig.getBlock()));
        BiBlockchainHomePageBlockConfigDO entity = toBlockConfigDO(blockConfig);
        if (existing == null) {
            entity.preInsert();
            blockConfigDAO.insert(entity);
            return;
        }
        entity.setId(existing.getId());
        entity.preUpdate();
        blockConfigDAO.updateById(entity);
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

    /**
     * 策略项 DO 转 DTO
     *
     * @param entity 策略项 DO, 可为 null
     * @return 策略项 DTO, 入参 null 返回 null
     */
    private HomePageStrategyDTO toStrategyDTO(BiBlockchainHomePageStrategyDO entity) {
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
     * 策略项 DTO 转 DO
     *
     * @param strategy 策略项 DTO
     * @return 策略项 DO
     */
    private BiBlockchainHomePageStrategyDO toStrategyDO(HomePageStrategyDTO strategy) {
        BiBlockchainHomePageStrategyDO entity = new BiBlockchainHomePageStrategyDO();
        entity.setBlock(strategy.getTypeCode().getBlock().getCode());
        entity.setTypeCode(strategy.getTypeCode().name());
        entity.setEnabled(strategy.getEnabled());
        entity.setDemoValue(strategy.getDemoValue());
        entity.setGrowthValue(strategy.getGrowthValue());
        entity.setSort(strategy.getSort());
        return entity;
    }

    /**
     * 块配置 DO 转 DTO
     *
     * @param entity 块配置 DO, 可为 null
     * @return 块配置 DTO, 入参 null 返回 null
     */
    private HomePageBlockConfigDTO toBlockConfigDTO(BiBlockchainHomePageBlockConfigDO entity) {
        if (entity == null) {
            return null;
        }
        return HomePageBlockConfigDTO.builder()
                .block(entity.getBlock())
                .intervalSeconds(entity.getIntervalSeconds())
                .randomCount(entity.getRandomCount())
                .build();
    }

    /**
     * 块配置 DTO 转 DO
     *
     * @param blockConfig 块配置 DTO
     * @return 块配置 DO
     */
    private BiBlockchainHomePageBlockConfigDO toBlockConfigDO(HomePageBlockConfigDTO blockConfig) {
        BiBlockchainHomePageBlockConfigDO entity = new BiBlockchainHomePageBlockConfigDO();
        entity.setBlock(blockConfig.getBlock());
        entity.setIntervalSeconds(blockConfig.getIntervalSeconds());
        entity.setRandomCount(blockConfig.getRandomCount());
        return entity;
    }
}
