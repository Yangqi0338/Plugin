package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.AdminEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.*;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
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
    /** 商品订单支付成功: OverviewDO(支付金额/支付订单, 首页实时概况) + MonthSummaryDO(本月订单数) */
    @Override
    public void onGoodsPaySuccess(AccountEnum.Client client, BigDecimal amount,
                                  LocalDateTime occurredAt, String eventId) {
        OverviewDO overview = new OverviewDO();
        overview.setPayAmount(amount);
        overview.setPayOrderCount(1);
        eventWriteDomain.write(overview, client, null, BiEventType.ORDER_PAY, occurredAt, eventId);

        // 本月累计: 订单支付时 +1
        MonthSummaryDO month = new MonthSummaryDO();
        month.setOrderCount(1);
        eventWriteDomain.write(month, client, null, BiEventType.ORDER_PAY, occurredAt, eventId);
        log.info("[BI] 商品订单支付: payAmount={}, 本月订单数+1", amount);
    }

    /** 订单创建(下单): OverviewDO.gmv+amount(下单交易额) + orderCount+1 + TradeDO.amount(近7日交易趋势) */
    @Override
    public void onOrderCreated(AccountEnum.Client client, BigDecimal amount,
                               LocalDateTime occurredAt, String eventId) {
        OverviewDO overview = new OverviewDO();
        overview.setGmv(amount);
        overview.setOrderCount(1);
        eventWriteDomain.write(overview, client, null, BiEventType.ORDER_CREATE, occurredAt, eventId);

        // 近7日交易趋势 / 月度GMV趋势: 下单交易额 +amount(按业务日路由, 查历史走日表)
        TradeDO trade = new TradeDO();
        trade.setAmount(amount);
        eventWriteDomain.write(trade, client, null, BiEventType.ORDER_CREATE, occurredAt, eventId);
        log.info("[BI] 订单创建(下单): gmv+{}, orderCount+1, 交易趋势 amount+{}", amount, amount);
    }

    /** 退款通过: TodoDO(售后中+1) + MonthSummaryDO(本月退款金额+refundAmount) */
    @Override
    public void onRefundPass(AccountEnum.Client client, Long userId, BigDecimal refundAmount,
                             LocalDateTime occurredAt, String eventId) {
        TodoDO todo = new TodoDO();
        todo.setRefundingDelta(1);
        eventWriteDomain.write(todo, client, userId, BiEventType.ORDER_REFUND, occurredAt, eventId);

        // 本月累计: 退款通过时 +refundAmount
        MonthSummaryDO month = new MonthSummaryDO();
        month.setRefundAmount(refundAmount);
        eventWriteDomain.write(month, client, userId, BiEventType.ORDER_REFUND, occurredAt, eventId);
        log.info("[BI] 退款通过: 金额 {}, 售后中+1, 本月退款金额+{}", refundAmount, refundAmount);
    }

    // ==================== 待接入 tag ====================

    /** 商品审核通过: OverviewDO.newGoodsCount+1(仅增不减, 审核通过即+1) */
    @Override
    public void onSpuAuditPass(AccountEnum.Client client, LocalDateTime occurredAt, String eventId) {
        OverviewDO overview = new OverviewDO();
        overview.setNewGoodsCount(1);
        eventWriteDomain.write(overview, client, null, BiEventType.GOODS_AUDIT_PASS, occurredAt, eventId);
        log.info("[BI] 商品审核通过: newGoodsCount+1");
    }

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

    /** 商户入驻: MonthSummaryDO.newEnterCount+1(仅增不减, 账户注册成功即+1) */
    @Override
    public void onMerchantRegistered(AccountEnum.Client client, Long accountId,
                                     LocalDateTime occurredAt, String eventId) {
        MonthSummaryDO month = new MonthSummaryDO();
        month.setNewEnterCount(1);
        eventWriteDomain.write(month, client, accountId, BiEventType.MERCHANT_REGISTER, occurredAt, eventId);
        log.info("[BI] 商户入驻: accountId={}", accountId);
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
