package com.newzkl.platform.plugin.appmarket.application.service.impl;

import com.newzkl.platform.base.biz.order.model.event.OrderGoodsSoldEvent;
import com.newzkl.platform.plugin.appmarket.application.service.AppMarketRewardSettlementService;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketAppOrderDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketPerformanceDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketRewardDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketRewardIssueDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketRightsGrantDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardPlanDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 应用市场奖励结算应用编排服务实现
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppMarketRewardSettlementServiceImpl implements AppMarketRewardSettlementService {

    private final AppMarketAppOrderDomain appMarketAppOrderDomain;
    private final AppMarketPerformanceDomain appMarketPerformanceDomain;
    private final AppMarketRightsGrantDomain appMarketRightsGrantDomain;
    private final AppMarketRewardDomain appMarketRewardDomain;
    private final AppMarketRewardIssueDomain appMarketRewardIssueDomain;

    /**
     * 支付成功处理: 落应用订单, 活动来源行发放权益, 并按支付完成节点结算与补发
     *
     * @param event 订单商品售出事件
     * @return 命中的应用订单, 无命中返回 null
     */
    @Override
    public AppMarketAppOrderDTO handlePaySuccess(OrderGoodsSoldEvent event) {
        AppMarketAppOrderDTO appOrder = appMarketAppOrderDomain.handlePaySuccess(event);
        if (appOrder == null) {
            log.debug("[appmarket][reward] 支付成功未命中应用, 仍按库内待结算应用订单结算, orderId={}",
                    event.getOrderId());
        } else {
            appMarketPerformanceDomain.recordPayment(appOrder);
            log.info("[appmarket][reward] 应用订单匹配, orderId={}, appId={}, appType={}, sourceAppId={}, accountId={}, goodsAmount={}, persist={}",
                    event.getOrderId(), appOrder.getAppId(), appOrder.getAppType(), appOrder.getSourceAppId(),
                    appOrder.getAccountId(), appOrder.getGoodsAmount(),
                    appOrder.getId() == null ? "EXISTED" : "CREATED");
            if (appOrder.getSourceAppId() != null) {
                boolean granted = appMarketRightsGrantDomain.issue(appOrder);
                log.info("[appmarket][rights] 权益发放完成, orderId={}, appId={}, accountId={}, granted={}",
                        event.getOrderId(), appOrder.getAppId(), appOrder.getAccountId(), granted);
            }
        }
        LocalDateTime payTime = event.getPayTime() == null ? event.getOccurredAt() : event.getPayTime();
        int issued = settleAndIssue(event.getOrderId(), AppMarketEnum.SettlementTime.PAYMENT_COMPLETED, payTime);
        log.info("[appmarket][reward] 支付成功处理完成, orderId={}, matched={}, issued={}",
                event.getOrderId(), appOrder != null, issued);
        return appOrder;
    }

    /**
     * 按结算节点结算并补发到期笔次
     *
     * @param orderId 订单主键
     * @param node 到达的结算节点
     * @param nodeTime 节点事件发生时间, 可空取当前时间
     * @return 本次发放成功的计划数
     */
    @Override
    public int settleAndIssue(Long orderId, AppMarketEnum.SettlementTime node, LocalDateTime nodeTime) {
        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(orderId, node, nodeTime);
        int issued = appMarketRewardIssueDomain.issueDueByOrder(orderId);
        log.info("[appmarket][reward] 节点结算完成, orderId={}, node={}, planCount={}, issued={}",
                orderId, node, plans.size(), issued);
        return issued;
    }
}
