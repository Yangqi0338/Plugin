package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * BI 事件写入领域服务
 *
 * <p>MQ Consumer 统一入口: 业务事件 → 写实时宽表(补偿增量/流量)。
 * 宽表字段 = 查询展示字段, 事件落库时算好, 查询不碰事实表。</p>
 *
 * <p>各方法末尾的 {@code occurredAt} 为业务真实发生时间(如支付成功时刻/退款通过时刻),
 * 写入宽表 {@code eventTime}; 上游未携带(为 null)时退化为消费时间并告警。</p>
 */
public interface AdminEventDomain {

    /** 支付成功(任何支付): OverviewDO.gmv/payOrderCount + PaymentSummaryDO.payAmount */
    void onPaySuccess(AccountEnum.Client client, Long userId, BigDecimal amount, LocalDateTime occurredAt);

    /** 商品订单支付成功: TradeDO + TodoDO + 排行 + CorrelationDO */
    void onGoodsPaySuccess(AccountEnum.Client client, Long userId, Long storeId, Long goodsId, BigDecimal amount,
                           LocalDateTime occurredAt);

    /** 退款通过: TodoDO(售后中+1) */
    void onRefundPass(AccountEnum.Client client, Long userId, BigDecimal refundAmount, LocalDateTime occurredAt);

    // ==================== 待接入 tag(事件类已定义, Consumer 待 tag) ====================

    /** 会员注册: MemberSummaryDO.memberCount+1 */
    void onMemberRegister(AccountEnum.Client client, Long memberId, String level, LocalDateTime occurredAt);

    /** 上链存证: OverviewDO.evidenceCount+1 + TradeDO.onChainCount+1 */
    void onEvidenceOnChain(AccountEnum.Client client, Long evidenceId, Long userId, LocalDateTime occurredAt);

    /** 库存变更: TodoDO.stockWarnDelta/soldOutDelta(阈值 BiProperties.stockWarnRatio) */
    void onInventoryChange(AccountEnum.Client client, Long goodsId, Long storeId, String status,
                           LocalDateTime occurredAt);

    /** 商品状态变更: GoodsStatusDO.onShelfCount/offShelfCount */
    void onGoodsStatus(AccountEnum.Client client, Long goodsId, String status, LocalDateTime occurredAt);
}
