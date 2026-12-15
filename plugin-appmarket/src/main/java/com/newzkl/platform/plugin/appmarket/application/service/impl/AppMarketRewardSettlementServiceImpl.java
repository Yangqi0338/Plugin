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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 应用市场奖励结算应用编排服务实现
 *
 * <p>结算事务内只生成计划, 到期笔次发放改在当前事务提交后独立上下文执行:
 * 单笔入账失败仅留待兜底任务重试, 不污染共享消费事务, 避免整条消息回滚重试</p>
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
    private final PlatformTransactionManager transactionManager;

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
        settleAndIssue(event.getOrderId(), AppMarketEnum.SettlementTime.PAYMENT_COMPLETED, payTime);
        log.info("[appmarket][reward] 支付成功处理完成, orderId={}, matched={}", event.getOrderId(), appOrder != null);
        return appOrder;
    }

    /**
     * 按结算节点结算并发放到期笔次
     *
     * <p>处于活动事务时仅生成计划并登记提交后发放, 避免单笔入账失败污染共享消费事务;
     * 无事务上下文时同步发放</p>
     *
     * @param orderId 订单主键
     * @param node 到达的结算节点
     * @param nodeTime 节点事件发生时间, 可空取当前时间
     * @return 同步发放成功的计划数, 事务内登记提交后发放返回 0
     */
    @Override
    public int settleAndIssue(Long orderId, AppMarketEnum.SettlementTime node, LocalDateTime nodeTime) {
        List<AppMarketRewardPlanDTO> plans = appMarketRewardDomain.settleByNode(orderId, node, nodeTime);
        if (inTransaction()) {
            registerAfterCommitIssue(orderId);
            log.info("[appmarket][reward] 节点结算完成, 等待事务提交后发放, orderId={}, node={}, planCount={}",
                    orderId, node, plans.size());
            return 0;
        }
        int issued = appMarketRewardIssueDomain.issueDueByOrder(orderId);
        log.info("[appmarket][reward] 节点结算完成, orderId={}, node={}, planCount={}, issued={}",
                orderId, node, plans.size(), issued);
        return issued;
    }

    /**
     * 判断当前线程是否处于活动事务
     *
     * @return 处于 Spring 活动事务返回 true
     */
    private boolean inTransaction() {
        return TransactionSynchronizationManager.isSynchronizationActive()
                && TransactionSynchronizationManager.isActualTransactionActive();
    }

    /**
     * 登记事务提交后发放
     *
     * <p>事务回滚不执行; 发放异常只记录日志, 不逸出回调干扰提交收尾, 失败计划留待兜底任务重试</p>
     *
     * @param orderId 订单主键
     */
    private void registerAfterCommitIssue(Long orderId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    int issued = issueAfterCommit(orderId);
                    log.info("[appmarket][reward] 事务提交后发放完成, orderId={}, issued={}", orderId, issued);
                } catch (Exception e) {
                    log.error("[appmarket][reward] 事务提交后发放异常, 留待兜底任务重试, orderId={}", orderId, e);
                }
            }
        });
    }

    /**
     * 事务提交后执行发放
     *
     * <p>afterCommit 时原事务连接资源仍绑定线程, 挂起后按无事务上下文执行,
     * 保持换算与钱包入账各自独立事务提交、失败笔次复用已落库换算结果</p>
     *
     * @param orderId 订单主键
     * @return 本次发放成功的计划数
     */
    private int issueAfterCommit(Long orderId) {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_NOT_SUPPORTED);
        Integer issued = template.execute(status -> appMarketRewardIssueDomain.issueDueByOrder(orderId));
        return issued == null ? 0 : issued;
    }
}
