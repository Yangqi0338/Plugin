package com.newzkl.platform.plugin.activity.application.service.impl;

import com.newzkl.platform.base.biz.market.facade.model.CciActivitySnapshotRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.plugin.activity.application.service.CciActivityCheckService;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityDomain;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityAggregateDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityGoodsDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciRefundFlags;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * CCI 活动下单校验服务实现
 *
 * <p>原 CciActivityProvider#checkAndSnapshot 逻辑原位迁入: RPC 契约与订单创建扩展点共用,
 * 快照构建口径单一权威 (slug 46 收窄改造)</p>
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class CciActivityCheckServiceImpl implements CciActivityCheckService {

    private final CciActivityDomain cciActivityDomain;

    @Override
    public CciActivitySnapshotRpcVO checkAndSnapshot(Long activityId, List<Long> goodsIds) {
        CciActivitySnapshotRpcVO vo = new CciActivitySnapshotRpcVO();
        vo.setUsable(false);
        CciActivityAggregateDTO aggregate = cciActivityDomain.detailAggregate(activityId);
        if (!cciActivityDomain.usableAt(aggregate, LocalDateTime.now())) {
            return vo;
        }
        CciActivityDTO activity = aggregate.getActivity();
        // 历史活动类型为空按分销活动处理; 新类型活动不进入分销下单链路
        if (activity.getType() != null && activity.getType() != CciActivityEnum.Type.DISTRIBUTION) {
            return vo;
        }
        vo.setUsable(true);
        vo.setActivityId(activity.getId());
        vo.setActivityNo(activity.getActivityNo());
        vo.setActivityName(activity.getName());
        vo.setSettleNode(activity.getSettleNode());
        vo.setRefundLimitList(fillRefundLimit(activity.getRefundFlags()));
        vo.setValidGoodsIds(intersectIds(goodsIds, validGoodsIds(activity.getId())));
        return vo;
    }

    /**
     * 转换售后/取消限制为限制项集合
     *
     * @param flags 活动售后限制配置, 空配置视为无限制
     * @return 限制项集合, 永不为 null
     */
    private List<CciActivityEnum.RefundFlag> fillRefundLimit(CciRefundFlags flags) {
        if (flags == null) {
            return List.of();
        }
        return flags.toFlagList();
    }

    /**
     * 活动有效商品 goods_id 集
     *
     * <p>取活动有效商品行 (state 有效且失效标记正常) 的 goodsId, 即铺货表 SPU 行 ID (store_goods.goods_id)</p>
     *
     * @param activityId 活动ID
     * @return 有效商品 goods_id 集, 永不为 null
     */
    private List<Long> validGoodsIds(Long activityId) {
        return cciActivityDomain.listGoods(activityId).stream()
                .map(CciActivityGoodsDTO::getGoodsId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    /**
     * 入参 goods_id 集与活动有效商品集取交集, 保持入参顺序
     *
     * @param queryIds    订单商品 goods_id 集
     * @param validGoodsIds 活动有效商品 goods_id 集
     * @return 交集
     */
    private List<Long> intersectIds(List<Long> queryIds, List<Long> validGoodsIds) {
        if (queryIds == null || queryIds.isEmpty() || validGoodsIds.isEmpty()) {
            return List.of();
        }
        Set<Long> validSet = new HashSet<>(validGoodsIds);
        return queryIds.stream().filter(validSet::contains).distinct().toList();
    }
}
