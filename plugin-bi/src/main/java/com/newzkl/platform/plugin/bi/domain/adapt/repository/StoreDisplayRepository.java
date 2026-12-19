package com.newzkl.platform.plugin.bi.domain.adapt.repository;

import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayPaceDTO;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStoreDTO;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStrategyDTO;

import java.util.List;
import java.util.Set;

/**
 * 门店展示配置仓储
 *
 * <p>策略/节奏/选中门店三表走库, 选中门店缓存走 Redis, 收发 DTO 不见 DO</p>
 *
 * @author noah
 */
public interface StoreDisplayRepository {

    /**
     * 查全部指标策略
     *
     * @return 策略列表(按排序号升序), 无数据返回空列表
     */
    List<StoreDisplayStrategyDTO> listStoreStrategies();

    /**
     * 插入或更新单个指标策略
     *
     * <p>按指标编码先查后写两段式: 存在则覆盖更新, 不存在则插入</p>
     *
     * @param row 策略项(含指标), 存在则按编码覆盖更新, 不存在则插入
     */
    void upsertStrategy(StoreDisplayStrategyDTO row);

    /**
     * 按指标编码更新当前累计演示值
     *
     * @param typeCode     指标编码
     * @param newDemoValue 新的累计演示值
     */
    void updateStoreDemoValue(String typeCode, long newDemoValue);

    /**
     * 查累加节奏配置(scene=STORE_DISPLAY + scope=GLOBAL 定位行)
     *
     * @return 节奏配置, 无行返回默认节奏(3 秒/3 个)
     */
    StoreDisplayPaceDTO getPace();

    /**
     * 保存累加节奏配置(scene=STORE_DISPLAY + scope=GLOBAL 定位行)
     *
     * @param pace 节奏配置
     */
    void upsertPace(StoreDisplayPaceDTO pace);

    /**
     * 查全部选中门店
     *
     * @return 选中门店列表, 无数据返回空列表
     */
    List<StoreDisplayStoreDTO> listStores();

    /**
     * 插入选中门店
     *
     * @param store 选中门店
     */
    void insertStore(StoreDisplayStoreDTO store);

    /**
     * 删除选中门店
     *
     * @param storeId 门店ID
     */
    void deleteStore(Long storeId);

    /**
     * 读选中门店缓存
     *
     * @return 选中门店ID集合, 缓存键不存在(未回填/已驱逐)返回 null
     */
    Set<Long> getSelectedStoreCache();

    /**
     * 写选中门店缓存(整包覆盖)
     *
     * @param storeIds 选中门店ID集合
     */
    void saveSelectedStoreCache(Set<Long> storeIds);

    /**
     * 驱逐选中门店缓存(增删门店后下次判定回源回填)
     */
    void deleteSelectedStoreCache();
}
