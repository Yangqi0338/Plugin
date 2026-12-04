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
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketStoreGoodsApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppGoodsRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppRepository;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppGoodsDTO;
import com.newzkl.platform.plugin.appmarket.model.support.AppMarketOrderBizSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 应用市场订单业务扩展点
 *
 * <p>自守卫: 只认领自持 bizType, 其他来源整单放行; 预下单校验来源应用存在、启用、已生效、
 * 订单商品全部属于应用商品集合 (与支付成功消费侧同口径), 不通过拦截建单;
 * 取消/售后限制本期不实现, 空实现放行</p>
 *
 * @author noah
 */
@Component
@RequiredArgsConstructor
public class AppMarketOrderBizExt implements OrderBizExt {

    private final AppMarketAppRepository appMarketAppRepository;
    private final AppMarketAppGoodsRepository appMarketAppGoodsRepository;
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
        List<Long> spuGoodsIds = appMarketStoreGoodsApi.spuGoodsIdsByStoreGoodsIds(storeGoodsIds);
        Set<Long> appGoodsIds = appMarketAppGoodsRepository.listByAppId(appId).stream()
                .map(AppMarketAppGoodsDTO::getGoodsId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        ThrowsException.isFalse(CollUtil.isNotEmpty(spuGoodsIds) && appGoodsIds.containsAll(spuGoodsIds),
                BaseErrorCode.PARAM, "部分商品不属于该应用");
    }

    /**
     * 取消订单前校验
     *
     * <p>应用市场本期不设取消限制, 空实现放行</p>
     *
     * @param orderRes 订单聚合
     */
    @Override
    public void preCancelCheck(OrderRes orderRes) {
    }

    /**
     * 售后发起前校验
     *
     * <p>应用市场本期不设售后限制, 空实现放行</p>
     *
     * @param orderRes 订单聚合
     * @param refundCommand 售后发起命令
     */
    @Override
    public void preRefundCheck(OrderRes orderRes, RefundCommand refundCommand) {
    }
}
