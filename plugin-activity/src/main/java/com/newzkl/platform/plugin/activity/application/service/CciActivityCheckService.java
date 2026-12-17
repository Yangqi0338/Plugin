package com.newzkl.platform.plugin.activity.application.service;

import com.newzkl.platform.base.biz.market.facade.model.CciActivitySnapshotRpcVO;

import java.util.List;

/**
 * CCI 活动下单校验服务
 *
 * <p>活动下单校验与快照构建的单一权威: RPC 契约 (CciActivityProvider#checkAndSnapshot) 与
 * 订单创建扩展点 (CciOrderCreateExt) 共用同一口径</p>
 *
 * @author noah
 */
public interface CciActivityCheckService {

    /**
     * 活动下单校验并构建快照
     *
     * <p>活动不可用时 usable=false 其余字段为空; 可用时回填活动摘要/结算节点/售后限制项,
     * 有效商品集取入参 goodsIds 与活动有效商品行 (goodsId 同源铺货行) 的交集</p>
     *
     * @param activityId 活动ID
     * @param goodsIds   订单商品 goods_id 集, 可空 (仅验活动可用性时传空)
     * @return 活动快照, 永不为 null
     */
    CciActivitySnapshotRpcVO checkAndSnapshot(Long activityId, List<Long> goodsIds);
}
