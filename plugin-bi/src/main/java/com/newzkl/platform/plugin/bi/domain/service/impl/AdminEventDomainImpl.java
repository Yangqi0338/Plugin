package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.plugin.bi.domain.service.AdminEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.*;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.enums.BiParticipantType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Arrays;

/**
 * BI 事件写入服务(admin 端)
 *
 * <p>业务事件统一入口: 写实时宽表(补偿增量/流量)。</p>
 *
 * <p>{@code eventTime} 语义 = 业务真实发生时间(由事件 {@code occurredAt} 透传), 不再是消费时间。
 * 公共字段填充与"按业务日路由写入实时表/日表"统一由 {@link BiEventWriteDomain} 承担,
 * 本类只按各指标口径组装宽表实体。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminEventDomainImpl implements AdminEventDomain {

    /** 完成事件幂等键前缀: 与同一任务创建事件行(taskNo)在同一宽表唯一索引下区分 */
    private static final String FINISH_EVENT_ID_PREFIX = "ai:finish:";

    private final BiEventWriteDomain eventWriteDomain;

    // ==================== 真实事件(已接 tag) ====================
    /** 商品订单支付成功: OverviewDO(支付金额/支付订单, 首页实时概况) */
    @Override
    public void onGoodsPaySuccess(AccountEnum.Client client, Long orderId, Money amount,
                                  LocalDateTime occurredAt, String eventId) {
        OverviewDO overview = new OverviewDO();
        overview.setPayAmount(amount);
        overview.setPayOrderCount(1);
        eventWriteDomain.write(overview, client, null, orderId, BiEventType.ORDER_PAY, occurredAt, eventId);
        log.info("[BI] 商品订单支付: orderId={}, payAmount={}", orderId, amount);
    }

    /** 会员订单正式提交: OverviewDO.gmv+amount + orderCount+1 + MonthSummaryDO 同口径累计 + TradeDO.amount(近7日交易趋势) */
    @Override
    public void onOrderCreated(AccountEnum.Client client, Long orderId, Money amount,
                               LocalDateTime occurredAt, String eventId) {
        OverviewDO overview = new OverviewDO();
        overview.setGmv(amount);
        overview.setOrderCount(1);
        eventWriteDomain.write(overview, client, null, orderId, BiEventType.ORDER_CREATE, occurredAt, eventId);

        // 本月累计与首页「今日交易额/今日订单数」保持下单口径一致
        MonthSummaryDO month = new MonthSummaryDO();
        month.setGmv(amount);
        month.setOrderCount(1);
        eventWriteDomain.write(month, client, null, orderId, BiEventType.ORDER_CREATE, occurredAt, eventId);

        // 近7日交易趋势 / 月度GMV趋势: 下单交易额 +amount(按业务日路由, 查历史走日表)
        TradeDO trade = new TradeDO();
        trade.setAmount(amount);
        eventWriteDomain.write(trade, client, null, orderId, BiEventType.ORDER_CREATE, occurredAt, eventId);
        log.info("[BI] 订单创建(下单): orderId={}, gmv+{}, orderCount+1, 交易趋势 amount+{}", orderId, amount, amount);
    }

    /** 退款通过: MonthSummaryDO.refundAmount+refundAmount(本月退款金额) */
    @Override
    public void onRefundPass(AccountEnum.Client client, Long refundId, Long originalOrderId, Money refundAmount,
                             OrderEnum.OrderType orderType, LocalDateTime occurredAt, String eventId) {
        if (refundId == null || refundAmount == null) {
            log.warn("[BI] 退款通过事件缺少售后单或金额, 跳过: refundId={}, amount={}", refundId, refundAmount);
            return;
        }
        if (originalOrderId == null) {
            log.warn("[BI] 退款通过事件缺少原交易主单, 金额保留但退款订单数无法归属: refundId={}", refundId);
        }
        // 本月累计: 退款通过时 +refundAmount
        MonthSummaryDO month = new MonthSummaryDO();
        month.setRefundAmount(refundAmount);
        month.setOriginalOrderId(originalOrderId);
        month.setMemberOrder(orderType == OrderEnum.OrderType.MEMBER);
        eventWriteDomain.write(month, client, null, refundId, BiEventType.ORDER_REFUND, occurredAt, eventId);
        log.info("[BI] 退款通过: refundId={}, 金额 {}, 本月退款金额+{}", refundId, refundAmount, refundAmount);
    }

    /** 门店开业: OverviewDO.newStoreCount+1，按门店主键去重累计历史存量 */
    @Override
    public void onStoreOpened(AccountEnum.Client client, Long storeId, LocalDateTime occurredAt, String eventId) {
        if (storeId == null) {
            log.warn("[BI] 门店开业事件缺少门店主键, 跳过");
            return;
        }
        OverviewDO overview = new OverviewDO();
        overview.setNewStoreCount(1);
        eventWriteDomain.write(overview, client, null, storeId, BiEventType.STORE_ENTER, occurredAt, eventId);
        log.info("[BI] 门店开业: storeId={}, newStoreCount+1", storeId);
    }

    // ==================== 待接入 tag ====================

    /** 商品审核通过: OverviewDO.newGoodsCount+1(仅增不减, 审核通过即+1) */
    @Override
    public void onSpuAuditPass(AccountEnum.Client client, Long spuId, LocalDateTime occurredAt, String eventId) {
        OverviewDO overview = new OverviewDO();
        overview.setNewGoodsCount(1);
        eventWriteDomain.write(overview, client, null, spuId, BiEventType.GOODS_AUDIT_PASS, occurredAt, eventId);
        log.info("[BI] 商品审核通过: spuId={}, newGoodsCount+1", spuId);
    }

    /** 会员注册: OverviewDO.memberCount+1(新增会员) + MonthSummaryDO.memberCount+1 */
    @Override
    public void onMemberRegister(AccountEnum.Client client, Long memberId, String level,
                                 LocalDateTime occurredAt, String eventId) {
        OverviewDO overview = new OverviewDO();
        overview.setMemberCount(1);
        eventWriteDomain.write(overview, client, memberId, memberId, BiEventType.MEMBER_REGISTER, occurredAt, eventId);

        MonthSummaryDO month = new MonthSummaryDO();
        month.setMemberCount(1);
        eventWriteDomain.write(month, client, memberId, memberId, BiEventType.MEMBER_REGISTER, occurredAt, eventId);
        log.info("[BI] 会员注册: memberId={}, level={}", memberId, level);
    }

    /** 商户入驻: MonthSummaryDO.newEnterCount+1(仅增不减, 账户注册成功即+1) */
    @Override
    public void onMerchantRegistered(AccountEnum.Client client, Long accountId,
                                     LocalDateTime occurredAt, String eventId) {
        MonthSummaryDO month = new MonthSummaryDO();
        month.setNewEnterCount(1);
        eventWriteDomain.write(month, client, accountId, accountId, BiEventType.MERCHANT_REGISTER, occurredAt, eventId);
        log.info("[BI] 商户入驻: accountId={}", accountId);
    }

    /** 主体接入: ParticipantTypeDO.participantCount+1, 事件类型按主体映射(供应商/门店/中台与 MMT 账号) */
    @Override
    public void onParticipantEnter(BiParticipantType participantType, Long participantId,
                               LocalDateTime occurredAt, String eventId) {
        if (participantType == null || participantId == null) {
            log.warn("[BI] 主体接入缺少类型或主体主键, 跳过: participantType={}, participantId={}", participantType, participantId);
            return;
        }
        ParticipantTypeDO participant = new ParticipantTypeDO();
        participant.setParticipantType(participantType.getCode());
        participant.setParticipantCount(1);
        BiEventType eventType = switch (participantType) {
            case SUPPLIER -> BiEventType.SUPPLIER_ENTER;
            case STORE -> BiEventType.STORE_ENTER;
            default -> BiEventType.PARTICIPANT_ENTER;
        };
        eventWriteDomain.write(participant, AccountEnum.Client.ADMIN, participantId, participantId, eventType, occurredAt, eventId);
        log.info("[BI] 主体接入: participantType={}, participantId={}", participantType, participantId);
    }

    /** AI 生成任务创建: AiOverviewDO.callCount+1, 任务号作幂等键 */
    @Override
    public void onAiGenerate(Long accountId, String taskNo, LocalDateTime occurredAt) {
        AiOverviewDO overview = new AiOverviewDO();
        overview.setCallCount(1);
        eventWriteDomain.write(overview, AccountEnum.Client.ADMIN, accountId, null, BiEventType.AI_GENERATE,
                occurredAt, taskNo);
        log.info("[BI] AI 生成任务: taskNo={}, 调用次数+1", taskNo);
    }

    /** AI 任务成功完成: AiOverviewDO.contentCount+successQuantity, 仅生图/生视频场景计入 */
    @Override
    public void onAiTaskFinish(Long accountId, String scene, Integer successQuantity, String taskNo,
                               LocalDateTime finishTime) {
        boolean contentScene = StrUtil.isNotBlank(scene)
                && Arrays.stream(AiEnum.ModelSceneCode.values()).anyMatch(code -> code.name().equals(scene));
        if (!contentScene) {
            log.info("[BI] AI 任务完成非生图/生视频场景, 不计生成内容: scene={}, taskNo={}", scene, taskNo);
            return;
        }
        if (successQuantity == null || successQuantity <= 0) {
            log.warn("[BI] AI 任务完成缺少有效成功数量, 不计生成内容: scene={}, taskNo={}, quantity={}",
                    scene, taskNo, successQuantity);
            return;
        }
        if (StrUtil.isBlank(taskNo)) {
            log.warn("[BI] AI 任务完成缺少任务号, 无法幂等, 跳过: scene={}, accountId={}", scene, accountId);
            return;
        }
        AiOverviewDO overview = new AiOverviewDO();
        overview.setContentCount(successQuantity);
        eventWriteDomain.write(overview, AccountEnum.Client.ADMIN, accountId, null, BiEventType.AI_TASK_FINISH,
                finishTime, FINISH_EVENT_ID_PREFIX + taskNo);
        log.info("[BI] AI 任务完成: taskNo={}, scene={}, 生成内容数量+{}", taskNo, scene, successQuantity);
    }
}
