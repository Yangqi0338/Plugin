package com.newzkl.platform.plugin.appmarket.application.ext;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.order.domain.ext.OrderBizExt;
import com.newzkl.platform.base.biz.order.model.req.OrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.req.OrderItemCommand;
import com.newzkl.platform.base.biz.order.model.req.RefundCommand;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketStoreGoodsApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppGoodsRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppOrderRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.support.AppMarketStoreScopeSupport;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDetailConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppGoodsDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.support.AppMarketOrderBizSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 应用市场订单业务扩展点
 *
 * <p>自守卫: 只认领自持 bizType, 其他来源整单放行; 预下单校验来源应用存在、启用、已生效、
 * 订单商品全部属于应用商品集合 (与支付成功消费侧同口径), 应用配置指定门店范围时按订单铺货行
 * 门店逐行校验, 不通过拦截建单; 取消/售后按订单应用事实快照的退款限制项拦截, 无事实行放行</p>
 *
 * @author noah
 */
@Component
@RequiredArgsConstructor
public class AppMarketOrderBizExt implements OrderBizExt {

    private final AppMarketAppRepository appMarketAppRepository;
    private final AppMarketAppGoodsRepository appMarketAppGoodsRepository;
    private final AppMarketAppOrderRepository appMarketAppOrderRepository;
    private final AppMarketStoreGoodsApi appMarketStoreGoodsApi;

    /**
     * 预下单来源应用准入校验
     *
     * @param command 建单命令 (携业务来源与订单商品铺货行)
     */
    @Override
    public void preCreateCheck(OrderCreateCommand command) {
        if (command == null || !AppMarketOrderBizSource.claims(command.getBizType())) {
            return;
        }
        Long appId = AppMarketOrderBizSource.parseAppId(command.getBizParam());
        ThrowsException.isNull(appId, BaseErrorCode.PARAM, "应用来源参数无效");
        AppMarketAppDTO app = appMarketAppRepository.get(appId);
        ThrowsException.isNull(app, BaseErrorCode.PARAM, "应用来源不存在");
        ThrowsException.isTrue(app.getStatus() != CommonEnum.YesOrNo.YES,
                BaseErrorCode.PARAM, "应用已停用");
        ThrowsException.isTrue(app.getEffectiveTime() == null || app.getEffectiveTime().isAfter(LocalDateTime.now()),
                BaseErrorCode.PARAM, "应用未生效");
        List<Long> storeGoodsIds = command.getOrderGoodsList().stream()
                .map(OrderItemCommand::getStoreGoodsId)
                .distinct()
                .collect(Collectors.toList());
        List<StoreGoodsDetailRpcVO> goodsRows = appMarketStoreGoodsApi.listOrderRowsByIds(storeGoodsIds);
        List<Long> spuGoodsIds = goodsRows.stream()
                .map(StoreGoodsDetailRpcVO::getGoodsId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Set<Long> appGoodsIds = appMarketAppGoodsRepository.listByAppId(appId).stream()
                .map(AppMarketAppGoodsDTO::getGoodsId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        ThrowsException.isFalse(CollUtil.isNotEmpty(spuGoodsIds) && appGoodsIds.containsAll(spuGoodsIds),
                BaseErrorCode.PARAM, "部分商品不属于该应用");
        checkStoreScope(app, storeGoodsIds, goodsRows);
    }

    /**
     * 校验订单铺货行门店在应用指定门店范围内
     *
     * <p>指定门店下逐行校验, 任一门店不在范围或无法解析即拦截; 全部范围或未配置放行</p>
     *
     * @param app 来源应用
     * @param storeGoodsIds 订单铺货行主键列表
     * @param goodsRows 订单铺货行明细 (与商品归属校验共用一次查询)
     */
    private void checkStoreScope(AppMarketAppDTO app, List<Long> storeGoodsIds,
                                 List<StoreGoodsDetailRpcVO> goodsRows) {
        AppMarketAppDetailConfig config = app.getDetailConfig();
        if (config == null || config.getStoreScopeType() != AppMarketEnum.StoreScopeType.SPECIFIED) {
            return;
        }
        Map<Long, Long> storeIdByGoodsId = goodsRows.stream()
                .filter(row -> row.getId() != null && row.getStoreId() != null)
                .collect(Collectors.toMap(StoreGoodsDetailRpcVO::getId, StoreGoodsDetailRpcVO::getStoreId,
                        (first, second) -> first));
        for (Long storeGoodsId : storeGoodsIds) {
            Long storeId = storeIdByGoodsId.get(storeGoodsId);
            ThrowsException.isNull(storeId, BaseErrorCode.PARAM, "订单门店无法解析");
            ThrowsException.isTrue(!AppMarketStoreScopeSupport.allows(config, storeId),
                    BaseErrorCode.PARAM, "订单门店不在应用门店范围内");
        }
    }

    /**
     * 取消订单前校验
     *
     * <p>应用订单事实快照含 NO_CANCEL 时拦截; 普通单/无事实行放行</p>
     *
     * @param orderRes 订单聚合
     */
    @Override
    public void preCancelCheck(OrderRes orderRes) {
        ThrowsException.isTrue(restricted(orderRes, AppMarketEnum.RefundRestriction.NO_CANCEL),
                BaseErrorCode.CUSTOM, "该应用不支持取消");
    }

    /**
     * 售后发起前校验
     *
     * <p>按售后类型映射退款限制项: 仅退款↔NO_REFUND_ONLY、退货退款↔NO_RETURN_REFUND;
     * 换货当前系统无售后类型, NO_EXCHANGE 暂无触发场景</p>
     *
     * @param orderRes 订单聚合
     * @param refundCommand 售后发起命令 (携售后类型)
     */
    @Override
    public void preRefundCheck(OrderRes orderRes, RefundCommand refundCommand) {
        if (refundCommand == null || refundCommand.getRefundType() == null) {
            return;
        }
        switch (refundCommand.getRefundType()) {
            case MONEY -> ThrowsException.isTrue(
                    restricted(orderRes, AppMarketEnum.RefundRestriction.NO_REFUND_ONLY),
                    BaseErrorCode.CUSTOM, "该应用不支持仅退款");
            case MONEY_GOODS -> ThrowsException.isTrue(
                    restricted(orderRes, AppMarketEnum.RefundRestriction.NO_RETURN_REFUND),
                    BaseErrorCode.CUSTOM, "该应用不支持退货退款");
        }
    }

    /**
     * 判定订单应用事实快照是否含指定退款限制项
     *
     * @param orderRes 订单聚合
     * @param restriction 退款限制项
     * @return 任一事实行含该限制项返回 true
     */
    private boolean restricted(OrderRes orderRes, AppMarketEnum.RefundRestriction restriction) {
        if (orderRes == null || orderRes.getId() == null) {
            return false;
        }
        return appMarketAppOrderRepository.listByOrderId(orderRes.getId()).stream()
                .anyMatch(fact -> fact.getRefundRestrictions() != null
                        && fact.getRefundRestrictions().contains(restriction));
    }
}
