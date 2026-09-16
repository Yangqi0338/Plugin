package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.AdminEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.CorrelationDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.GoodsRankDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.GoodsStatusDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.MemberSummaryDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.MonthSummaryDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.OverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.PaymentSummaryDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.StoreRankDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.TodoDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.TradeDO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * BI 事件写入服务(admin 端)
 *
 * <p>MQ Consumer 统一入口: 业务事件 → 写实时宽表(补偿增量/流量)。
 * 宽表字段 = 查询展示字段, 事件落库时算好, 查询不碰事实表。</p>
 *
 * <p>{@code eventTime} 语义 = 业务真实发生时间(由事件 {@code occurredAt} 透传), 不再是消费时间。
 * 公共字段填充与"按业务日路由写入实时表/日表"统一由 {@link BiEventWriteDomain} 承担,
 * 本类只按各指标口径组装宽表实体。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminEventDomainImpl implements AdminEventDomain {

    private final BiEventWriteDomain eventWriteDomain;

    // ==================== 真实事件(已接 tag) ====================

    /** 支付成功(任何支付): OverviewDO.gmv/payOrderCount + PaymentSummaryDO.payAmount */
    @Override
    public void onPaySuccess(AccountEnum.Client client, Long userId, BigDecimal amount, LocalDateTime occurredAt,
                             String eventId) {
        OverviewDO overview = new OverviewDO();
        overview.setGmv(amount);
        overview.setPayOrderCount(1);
        eventWriteDomain.write(overview, client, userId, BiEventType.ORDER_PAY, occurredAt, eventId);

        PaymentSummaryDO payment = new PaymentSummaryDO();
        payment.setPayAmount(amount);
        eventWriteDomain.write(payment, client, userId, BiEventType.PAYMENT_PAY, occurredAt, eventId);
    }

    /** 商品订单支付成功: TradeDO + TodoDO + 排行 + CorrelationDO */
    @Override
    public void onGoodsPaySuccess(AccountEnum.Client client, Long userId, Long storeId, Long goodsId,
                                  BigDecimal amount, LocalDateTime occurredAt, String eventId) {
        TradeDO trade = new TradeDO();
        trade.setAmount(amount);
        trade.setOnChainCount(0);
        eventWriteDomain.write(trade, client, userId, BiEventType.ORDER_PAY, occurredAt, eventId);

        TodoDO todo = new TodoDO();
        todo.setWaitPayDelta(-1);
        todo.setWaitDeliveryDelta(1);
        eventWriteDomain.write(todo, client, userId, BiEventType.ORDER_PAY, occurredAt, eventId);

        if (goodsId != null) {
            GoodsRankDO rank = new GoodsRankDO();
            rank.setGoodsId(goodsId);
            rank.setSalesCount(1);
            rank.setSalesAmount(amount);
            eventWriteDomain.write(rank, client, userId, BiEventType.ORDER_PAY, occurredAt, eventId);
        }

        if (storeId != null) {
            StoreRankDO storeRank = new StoreRankDO();
            storeRank.setStoreId(storeId);
            storeRank.setSalesAmount(amount);
            eventWriteDomain.write(storeRank, client, userId, BiEventType.ORDER_PAY, occurredAt, eventId);
        }

        CorrelationDO corr = new CorrelationDO();
        corr.setAmount(amount);
        corr.setOrderCount(1);
        corr.setOnChainCount(0);
        eventWriteDomain.write(corr, client, userId, BiEventType.ORDER_PAY, occurredAt, eventId);
    }

    /** 退款通过: TodoDO(售后中+1) */
    @Override
    public void onRefundPass(AccountEnum.Client client, Long userId, BigDecimal refundAmount,
                             LocalDateTime occurredAt, String eventId) {
        TodoDO todo = new TodoDO();
        todo.setRefundingDelta(1);
        eventWriteDomain.write(todo, client, userId, BiEventType.ORDER_REFUND, occurredAt, eventId);
        log.info("退款通过: 金额 {}, 售后中+1", refundAmount);
    }

    // ==================== 待接入 tag ====================

    /** 会员注册: OverviewDO(新增会员)+1 + MemberSummaryDO.memberCount+1 + MonthSummaryDO(新增会员)+1 */
    @Override
    public void onMemberRegister(AccountEnum.Client client, Long memberId, String level,
                                 LocalDateTime occurredAt, String eventId) {
        OverviewDO overview = new OverviewDO();
        overview.setMemberCount(1);
        eventWriteDomain.write(overview, client, memberId, BiEventType.MEMBER_REGISTER, occurredAt, eventId);

        MemberSummaryDO member = new MemberSummaryDO();
        member.setMemberCount(1);
        eventWriteDomain.write(member, client, memberId, BiEventType.MEMBER_REGISTER, occurredAt, eventId);

        MonthSummaryDO month = new MonthSummaryDO();
        month.setMemberCount(1);
        eventWriteDomain.write(month, client, memberId, BiEventType.MEMBER_REGISTER, occurredAt, eventId);
        log.info("[BI] 会员注册: memberId={}, level={}", memberId, level);
    }

    /** 上链存证: OverviewDO.evidenceCount+1 + TradeDO.onChainCount+1 */
    @Override
    public void onEvidenceOnChain(AccountEnum.Client client, Long evidenceId, Long userId,
                                  LocalDateTime occurredAt, String eventId) {
        OverviewDO overview = new OverviewDO();
        overview.setEvidenceCount(1);
        eventWriteDomain.write(overview, client, userId, BiEventType.EVIDENCE_ON_CHAIN, occurredAt, eventId);

        TradeDO trade = new TradeDO();
        trade.setOnChainCount(1);
        eventWriteDomain.write(trade, client, userId, BiEventType.EVIDENCE_ON_CHAIN, occurredAt, eventId);
        log.info("[BI] 上链存证: evidenceId={}, userId={}", evidenceId, userId);
    }

    /** 库存变更: TodoDO.stockWarnDelta/soldOutDelta(阈值 BiProperties.stockWarnRatio) */
    @Override
    public void onInventoryChange(AccountEnum.Client client, Long goodsId, Long storeId, String status,
                                  LocalDateTime occurredAt, String eventId) {
        TodoDO todo = new TodoDO();
        if ("SOLD_OUT".equals(status)) {
            todo.setSoldOutDelta(1);
        } else if ("WARN".equals(status)) {
            todo.setStockWarnDelta(1);
        }
        eventWriteDomain.write(todo, client, null, BiEventType.INVENTORY_CHANGE, occurredAt, eventId);
        log.info("[BI] 库存变更: goodsId={}, storeId={}, status={}", goodsId, storeId, status);
    }

    /** 商品状态变更: GoodsStatusDO.onShelfCount/offShelfCount */
    @Override
    public void onGoodsStatus(AccountEnum.Client client, Long goodsId, String status,
                              LocalDateTime occurredAt, String eventId) {
        GoodsStatusDO goods = new GoodsStatusDO();
        if ("ON_SHELF".equals(status)) {
            goods.setOnShelfCount(1);
        } else if ("OFF_SHELF".equals(status)) {
            goods.setOffShelfCount(1);
        }
        eventWriteDomain.write(goods, client, null, BiEventType.GOODS_ONLINE, occurredAt, eventId);
        log.info("[BI] 商品状态变更: goodsId={}, status={}", goodsId, status);
    }
}
