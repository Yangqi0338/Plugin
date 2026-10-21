package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

import java.time.LocalDateTime;

/**
 * BI 事件写入领域服务
 *
 * <p>MQ Consumer 统一入口: 业务事件 → 写实时宽表(补偿增量/流量)。
 * 宽表字段 = 查询展示字段, 事件落库时算好, 查询不碰事实表。</p>
 *
 * <p>各方法末尾的 {@code occurredAt} 为业务真实发生时间(如支付成功时刻/退款通过时刻),
 * 写入宽表 {@code eventTime}; 上游未携带(为 null)时退化为消费时间并告警。
 * 其后的 {@code eventId} 是数据库级幂等键(取生产端本地消息 id): 缺失则告警跳过, 重复则由宽表
 * {@code uk_event_id} 挡住 —— 两层都在 {@code BiEventWriteDomain} 一处实现</p>
 */
public interface AdminEventDomain {


    /**
     * 商品订单支付成功: OverviewDO(支付金额/支付订单)
     *
     * @param client     统计端
     * @param orderId    订单主键(事实单据主键, 用于明细追溯)
     * @param amount     支付金额
     * @param occurredAt 业务真实发生时间(支付成功时刻), 为 null 时退化为消费时间并告警
     * @param eventId    事件ID(数据库级幂等键)
     */
    void onGoodsPaySuccess(AccountEnum.Client client, Long orderId, Money amount,
                           LocalDateTime occurredAt, String eventId);

    /**
     * 订单创建(下单): OverviewDO.gmv+amount + orderCount+1 + MonthSummaryDO.gmv+amount + orderCount+1
     *
     * <p>本月累计与首页「今日交易额/今日订单数」同为下单口径, 均在创建时累计</p>
     *
     * @param client     统计端
     * @param orderId    订单主键(事实单据主键, 用于明细追溯)
     * @param amount     下单金额
     * @param occurredAt 业务真实发生时间(下单时刻), 为 null 时退化为消费时间并告警
     * @param eventId    事件ID(数据库级幂等键)
     */
    void onOrderCreated(AccountEnum.Client client, Long orderId, Money amount,
                        LocalDateTime occurredAt, String eventId);

    /**
     * 退款通过: MonthSummaryDO.refundAmount+refundAmount(本月退款金额)
     *
     * @param client      统计端
     * @param refundId    售后单主键(事实单据主键, 用于明细追溯)
     * @param userId      归属主体
     * @param refundAmount 退款金额
     * @param occurredAt  业务真实发生时间(退款通过时刻), 为 null 时退化为消费时间并告警
     * @param eventId     事件ID(数据库级幂等键)
     */
    void onRefundPass(AccountEnum.Client client, Long refundId, Long userId, Money refundAmount,
                      LocalDateTime occurredAt, String eventId);

    // ==================== 待接入 tag(事件类已定义, Consumer 待 tag) ====================

    /**
     * 商品审核通过: OverviewDO.newGoodsCount+1(仅增不减, 审核通过即+1)
     *
     * @param client     统计端
     * @param spuId      SPU 主键(事实单据主键, 用于明细追溯)
     * @param occurredAt 业务真实发生时间(审核通过时刻), 为 null 时退化为消费时间并告警
     * @param eventId    事件ID(数据库级幂等键)
     */
    void onSpuAuditPass(AccountEnum.Client client, Long spuId, LocalDateTime occurredAt, String eventId);

    /** 会员注册: OverviewDO.memberCount+1(新增会员) + MonthSummaryDO.memberCount+1 */
    void onMemberRegister(AccountEnum.Client client, Long memberId, String level, LocalDateTime occurredAt,
                          String eventId);

    /** 商户入驻: MonthSummaryDO.newEnterCount+1(仅增不减) */
    void onMerchantRegistered(AccountEnum.Client client, Long accountId, LocalDateTime occurredAt, String eventId);

    /** 上链存证: OverviewDO.evidenceCount+1 + TradeDO.onChainCount+1 */
    void onEvidenceOnChain(AccountEnum.Client client, Long evidenceId, Long userId, LocalDateTime occurredAt,
                           String eventId);

    /**
     * AI 生成任务创建: AiOverviewDO.callCount+1(调用次数) + contentCount+1(生成内容数量)
     *
     * @param accountId  账号 ID(归属主体)
     * @param taskNo     本平台任务号, 兼作宽表幂等键
     * @param occurredAt 业务真实发生时间(任务创建时刻), 为 null 时退化为消费时间并告警
     */
    void onAiGenerate(Long accountId, String taskNo, LocalDateTime occurredAt);
}
