package com.newzkl.platform.plugin.bi.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStoreDTO;
import com.newzkl.platform.plugin.bi.model.query.StoreSelectableQuery;
import com.newzkl.platform.plugin.bi.model.req.store.StoreDisplayConfigSaveReq;
import com.newzkl.platform.plugin.bi.model.req.store.StoreDisplayStoreAddReq;
import com.newzkl.platform.plugin.bi.model.req.store.StoreDisplayStoreRemoveReq;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDisplayConfigRes;

import java.util.List;

/**
 * 门店展示配置应用编排服务
 *
 * <p>管理后台「门店数据累加配置」页用例编排: 指标/节奏配置查询保存、选中门店增删查、
 * 可选门店分页; 展示数据值 = 真实(选中门店聚合) + 演示 在本层合成, 领域层只持有演示值</p>
 *
 * @author noah
 */
public interface StoreDisplayConfigService {

    /**
     * 门店展示配置查询
     *
     * <p>指标策略(枚举序补全) + 累加节奏; 展示数据值按选中门店聚合真实值后与演示值合成</p>
     *
     * @return 配置出参
     */
    StoreDisplayConfigRes config();

    /**
     * 门店展示配置整包保存
     *
     * <p>校验触发间隔秒数≥1、随机累加个数≥1、单次增长值≥0(非法抛业务异常);
     * 保存后不推送——仅累加任务抽中 dataflow 类指标才触发推送</p>
     *
     * @param req 整包保存请求
     */
    void saveConfig(StoreDisplayConfigSaveReq req);

    /**
     * 已选门店列表
     *
     * @return 选中门店列表, 无数据返回空列表
     */
    List<StoreDisplayStoreDTO> listSelectedStores();

    /**
     * 添加选中门店
     *
     * <p>应用层查重: 已选中门店重复添加幂等返回成功, 不重复落库</p>
     *
     * @param req 添加请求(门店ID + 名称快照)
     */
    void addStore(StoreDisplayStoreAddReq req);

    /**
     * 移除选中门店
     *
     * @param req 移除请求(门店ID)
     */
    void removeStore(StoreDisplayStoreRemoveReq req);

    /**
     * 可选门店分页
     *
     * <p>管理端门店分页出站口查询后, 应用层排除已选门店</p>
     *
     * @param query 分页查询(名称关键字/页码/页大小)
     * @return 门店分页(排除已选)
     */
    Page<StoreDisplayStoreDTO> selectableStores(StoreSelectableQuery query);
}
