package com.newzkl.platform.plugin.activity.application.ext;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.market.facade.model.CciActivitySnapshotRpcVO;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.ext.OrderBizExt;
import com.newzkl.platform.base.biz.order.model.req.OrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.req.OrderItemCommand;
import com.newzkl.platform.base.biz.order.model.req.RefundCommand;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.plugin.activity.application.service.CciActivityCheckService;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityOrderRelationDomain;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityOrderRelationDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciRefundFlags;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * CCI 分销活动订单业务扩展点实现
 *
 * <p>创建/取消/退款三个挂点均为前置校验, 自守卫: 普通单 (ext_column2 无活动标记/无 activityId) 直接放行;
 * 取消/退款按订单关联快照的售后限制项拦截, 限制项语义不出活动侧</p>
 *
 * @author noah
 */
@Component
@RequiredArgsConstructor
public class CciOrderBizExt implements OrderBizExt {
    private final CciActivityCheckService cciActivityCheckService;
    private final CciActivityOrderRelationDomain cciActivityOrderRelationDomain;
    private final GoodsApi goodsApi;

    /**
     * 预下单活动校验
     *
     * @param command 建单命令 (携 activityId 与订单商品铺货行)
     */
    @Override
    public void preCreateCheck(OrderCreateCommand command) {
        if (command == null || command.getActivityId() == null) {
            return;
        }
        List<Long> goodsIdList = resolveGoodsIds(command);
        ThrowsException.isTrue(CollUtil.isEmpty(goodsIdList), BaseErrorCode.CUSTOM, "部分商品不在CCI分销活动内");
        CciActivitySnapshotRpcVO vo = cciActivityCheckService.checkAndSnapshot(command.getActivityId(), goodsIdList);
        ThrowsException.isFalse(Boolean.TRUE.equals(vo.getUsable()), BaseErrorCode.CUSTOM, "CCI分销活动不可用或已结束");
        Set<Long> validGoodsIds = new HashSet<>(vo.getValidGoodsIds() == null ? List.of() : vo.getValidGoodsIds());
        ThrowsException.isFalse(validGoodsIds.containsAll(goodsIdList), BaseErrorCode.CUSTOM, "部分商品不在CCI分销活动内");
    }

    /**
     * 取消订单活动校验
     *
     * <p>活动配置不支持取消时拦截, 普通单/无关联记录放行</p>
     *
     * @param orderRes 订单聚合
     */
    @Override
    public void preCancelCheck(OrderRes orderRes) {
        CciRefundFlags flags = relationFlags(orderRes);
        if (flags == null) {
            return;
        }
        ThrowsException.isTrue(Boolean.TRUE.equals(flags.getNoCancel()), BaseErrorCode.CUSTOM, "该订单参与的活动不支持取消");
    }

    /**
     * 售后发起活动校验
     *
     * <p>按售后类型映射售后限制项: 仅退款↔noRefundOnly、退货退款↔noReturnRefund;
     * 换货当前系统无售后类型, noExchange 暂无触发场景</p>
     *
     * @param orderRes 订单聚合
     * @param refundCommand 售后发起命令 (携售后类型)
     */
    @Override
    public void preRefundCheck(OrderRes orderRes, RefundCommand refundCommand) {
        if (refundCommand == null || refundCommand.getRefundType() == null) {
            return;
        }
        CciRefundFlags flags = relationFlags(orderRes);
        if (flags == null) {
            return;
        }
        switch (refundCommand.getRefundType()) {
            case MONEY -> ThrowsException.isTrue(Boolean.TRUE.equals(flags.getNoRefundOnly()),
                    BaseErrorCode.CUSTOM, "该订单参与的活动不支持仅退款");
            case MONEY_GOODS -> ThrowsException.isTrue(Boolean.TRUE.equals(flags.getNoReturnRefund()),
                    BaseErrorCode.CUSTOM, "该订单参与的活动不支持退货退款");
        }
    }

    /**
     * 读订单关联快照的售后限制标记
     *
     * @param orderRes 订单聚合
     * @return 限制标记, 普通单 (无活动标记/无关联记录) 返回 null 放行
     */
    private CciRefundFlags relationFlags(OrderRes orderRes) {
        if (orderRes == null || orderRes.getExtColumn2() == null || orderRes.getId() == null) {
            return null;
        }
        List<CciActivityOrderRelationDTO> records = cciActivityOrderRelationDomain.listByOrderIds(List.of(orderRes.getId()));
        if (records.isEmpty()) {
            return null;
        }
        return CciRefundFlags.fromFlagList(records.get(0).getRefundLimitList());
    }

    /**
     * 订单商品铺货行换码 goods_id
     *
     * @param command 建单命令 (携订单商品铺货行)
     * @return goods_id 集, 可能为空
     */
    private List<Long> resolveGoodsIds(OrderCreateCommand command) {
        List<Long> storeGoodsIdList = command.getOrderGoodsList().stream()
                .map(OrderItemCommand::getStoreGoodsId)
                .distinct()
                .collect(Collectors.toList());
        return goodsApi.storeGoodsByIds(storeGoodsIdList).stream()
                .map(StoreGoodsDetailRpcVO::getGoodsId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }
}
