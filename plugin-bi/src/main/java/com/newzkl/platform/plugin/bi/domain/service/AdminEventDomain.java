package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.plugin.bi.model.enums.BiParticipantType;

import java.time.LocalDateTime;

/**
 * BI 事件写入领域服务
 *
 * <p>业务事件统一入口: 写实时宽表(补偿增量/流量)。</p>
 *
 * <p>各方法末尾的 {@code occurredAt} 为业务真实发生时间(如支付成功时刻/退款通过时刻),
 * 写入宽表 {@code eventTime}; 上游未携带(为 null)时退化为消费时间并告警。
 * 其后的 {@code eventId} 是幂等键: 缺失则告警跳过, 重复则丢弃 —— 都在 {@code BiEventWriteDomain} 一处实现</p>
 */
public interface AdminEventDomain {

    /**
     * 商品订单支付成功: OverviewDO(支付金额/支付订单)
     *
     * @param client     统计端
     * @param orderId    订单主键(事实单据主键, 用于明细追溯)
     * @param amount     支付金额
     * @param occurredAt 业务真实发生时间(支付成功时刻), 为 null 时退化为消费时间并告警
     * @param eventId    事件ID(幂等键)
     */
    void onGoodsPaySuccess(AccountEnum.Client client, Long orderId, Money amount,
                           LocalDateTime occurredAt, String eventId);

    /**
     * 会员订单正式提交: OverviewDO.gmv+amount + orderCount+1 + MonthSummaryDO.gmv+amount + orderCount+1
     *
     * <p>本月累计与首页「今日交易额/今日订单数」同为会员正式提交口径, 均在正式落库后累计</p>
     *
     * @param client     统计端
     * @param orderId    订单主键(事实单据主键, 用于明细追溯)
     * @param amount     正式提交交易额
     * @param occurredAt 业务真实发生时间(正式提交时刻), 为 null 时退化为消费时间并告警
     * @param eventId    事件ID(幂等键)
     */
    void onOrderCreated(AccountEnum.Client client, Long orderId, Money amount,
                        LocalDateTime occurredAt, String eventId);

    /**
     * 退款通过: MonthSummaryDO.refundAmount+refundAmount(本月退款金额)
     *
     * @param client      统计端
     * @param refundId    售后单主键(事实单据主键, 用于明细追溯)
     * @param originalOrderId 原交易主单
     * @param refundAmount 退款金额
     * @param orderType   订单类型，用于区分会员订单与渠道商采购单
     * @param occurredAt  业务真实发生时间(退款通过时刻), 为 null 时退化为消费时间并告警
     * @param eventId     事件ID(幂等键)
     */
    void onRefundPass(AccountEnum.Client client, Long refundId, Long originalOrderId, Money refundAmount,
                      OrderEnum.OrderType orderType, LocalDateTime occurredAt, String eventId);

    /**
     * 门店开业: OverviewDO.newStoreCount+1
     *
     * @param client     统计端
     * @param storeId    门店主键(事实单据主键，用于门店存量去重)
     * @param occurredAt 业务真实发生时间(门店开业时刻), 为 null 时退化为消费时间并告警
     * @param eventId    事件ID(幂等键)
     */
    void onStoreOpened(AccountEnum.Client client, Long storeId, LocalDateTime occurredAt, String eventId);

    // ==================== 待接入 tag(事件类已定义, Consumer 待 tag) ====================

    /**
     * 商品审核通过: OverviewDO.newGoodsCount+1(仅增不减, 审核通过即+1)
     *
     * @param client     统计端
     * @param spuId      SPU 主键(事实单据主键, 用于明细追溯)
     * @param occurredAt 业务真实发生时间(审核通过时刻), 为 null 时退化为消费时间并告警
     * @param eventId    事件ID(幂等键)
     */
    void onSpuAuditPass(AccountEnum.Client client, Long spuId, LocalDateTime occurredAt, String eventId);

    /** 会员注册: OverviewDO.memberCount+1(新增会员) + MonthSummaryDO.memberCount+1 */
    void onMemberRegister(AccountEnum.Client client, Long memberId, String level, LocalDateTime occurredAt,
                          String eventId);

    /** 商户入驻: MonthSummaryDO.newEnterCount+1(仅增不减) */
    void onMerchantRegistered(AccountEnum.Client client, Long accountId, LocalDateTime occurredAt, String eventId);

    /**
     * 主体接入: ParticipantTypeDO.participantCount+1(数字底座「接入经营主体」, 仅增不减)
     *
     * <p>供应商/数字中台/MMT 账号注册、门店创建成功各 +1, 按 {@code participantType} 区分;
     * 事件类型按主体映射: SUPPLIER→SUPPLIER_ENTER / STORE→STORE_ENTER / 其余→PARTICIPANT_ENTER</p>
     *
     * @param participantType 主体类型(见 BiParticipantType)
     * @param participantId   主体主键(账号 ID 或门店 ID, 用于明细追溯与幂等)
     * @param occurredAt  业务真实发生时间(注册/创建成功时刻), 为 null 时退化为消费时间并告警
     * @param eventId     事件ID(幂等键)
     */
    void onParticipantEnter(BiParticipantType participantType, Long participantId, LocalDateTime occurredAt, String eventId);

    /**
     * AI 生成任务创建: AiOverviewDO.callCount+1(调用次数)
     *
     * @param accountId  账号 ID(归属主体)
     * @param taskNo     本平台任务号, 兼作宽表幂等键
     * @param occurredAt 业务真实发生时间(任务创建时刻), 为 null 时退化为消费时间并告警
     */
    void onAiGenerate(Long accountId, String taskNo, LocalDateTime occurredAt);

    /**
     * AI 任务成功完成: AiOverviewDO.contentCount+successQuantity(生成内容数量)
     *
     * <p>仅生图/生视频场景计入, 单张图片记 1、单个视频记 1; 标题生成及其他场景不计入</p>
     *
     * @param accountId       账号 ID(归属主体)
     * @param scene           场景代码
     * @param successQuantity 成功数量(生图张数/视频条数), 为空或非正数时跳过
     * @param taskNo          本平台任务号(视频为批次号), 兼作宽表幂等键
     * @param finishTime      业务真实发生时间(任务成功时刻), 为 null 时退化为消费时间并告警
     */
    void onAiTaskFinish(Long accountId, String scene, Integer successQuantity, String taskNo,
                        LocalDateTime finishTime);
}
