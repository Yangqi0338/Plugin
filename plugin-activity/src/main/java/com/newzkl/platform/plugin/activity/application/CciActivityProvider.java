package com.newzkl.platform.plugin.activity.application;

import com.newzkl.platform.plugin.activity.application.service.CciActivityGoodsService;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityDomain;
import com.newzkl.platform.plugin.activity.domain.service.OrderActivityDomain;
import com.newzkl.platform.base.biz.market.facade.CciActivityFacade;
import com.newzkl.platform.base.biz.market.facade.model.CciActivitySnapshotRpcVO;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderActivityBindRpcReq;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderActivityRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderActivityRpcVO;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderCheckRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.CciSelfAwardRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.CciSelfAwardRpcVO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityAggregateDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityGoodsDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciAwardAmountDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciRefundFlags;
import com.newzkl.platform.plugin.activity.model.dto.OrderActivityDTO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * CCI 分销活动对外契约实现（inbound provider）
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class CciActivityProvider implements CciActivityFacade {

    private final CciActivityDomain cciActivityDomain;
    private final CciActivityGoodsService cciActivityGoodsService;
    private final OrderActivityDomain orderActivityDomain;

    @Override
    public CciActivitySnapshotRpcVO checkAndSnapshot(CciOrderCheckRpcQuery query) {
        CciActivitySnapshotRpcVO vo = new CciActivitySnapshotRpcVO();
        vo.setUsable(false);
        CciActivityAggregateDTO aggregate = cciActivityDomain.detailAggregate(query.getActivityId());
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
        vo.setValidGoodsIds(intersectIds(query.getGoodsIds(), validGoodsIds(activity.getId())));
        return vo;
    }

    @Override
    public CciSelfAwardRpcVO selfAward(CciSelfAwardRpcQuery query) {
        CciSelfAwardRpcVO vo = new CciSelfAwardRpcVO();
        vo.setUsable(false);
        // 活动不可用不展示奖励 (对齐活动专区商品卡整组剔除语义)
        if (!cciActivityDomain.checkActivityUsable(query.getActivityId())) {
            return vo;
        }
        // 商品不在活动有效商品集内不展示奖励
        if (!cciActivityDomain.validSpuIds(query.getActivityId()).contains(query.getSpuId())) {
            return vo;
        }
        // 计算口径与活动专区商品卡单一权威一致, 无第一代配置留空
        CciAwardAmountDTO amounts = cciActivityGoodsService.selfAwardAmounts(query.getActivityId(), query.getSellPrice());
        if (amounts == null) {
            return vo;
        }
        vo.setUsable(true);
        vo.setCciAmount(amounts.getCciAmount());
        vo.setCommissionAmount(amounts.getCommissionAmount());
        return vo;
    }

    @Override
    public void bindOrderActivity(CciOrderActivityBindRpcReq req) {
        orderActivityDomain.bind(TransferUtils.transfer(req, OrderActivityDTO.class));
    }

    @Override
    public List<CciOrderActivityRpcVO> listOrderActivity(CciOrderActivityRpcQuery query) {
        List<OrderActivityDTO> records = orderActivityDomain.listByOrderIds(query.getOrderIdList());
        return TransferUtils.transfers(records, CciOrderActivityRpcVO.class);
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
