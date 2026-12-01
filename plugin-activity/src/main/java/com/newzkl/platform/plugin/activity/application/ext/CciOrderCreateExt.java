package com.newzkl.platform.plugin.activity.application.ext;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.market.facade.model.CciActivitySnapshotRpcVO;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.ext.OrderCreateExt;
import com.newzkl.platform.base.biz.order.model.req.OrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.req.OrderItemCommand;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.plugin.activity.application.service.CciActivityCheckService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * CCI 分销活动订单创建扩展点实现
 *
 * @author noah
 */
@Component
@RequiredArgsConstructor
public class CciOrderCreateExt implements OrderCreateExt {
    private final CciActivityCheckService cciActivityCheckService;
    private final GoodsApi goodsApi;

    /**
     * 预下单活动校验
     *
     * @param command 建单命令 (携 activityId 与订单商品铺货行)
     */
    @Override
    public void preOrderCheck(OrderCreateCommand command) {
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
