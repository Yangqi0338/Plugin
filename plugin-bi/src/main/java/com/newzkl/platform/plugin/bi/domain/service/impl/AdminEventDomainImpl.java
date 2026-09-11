package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.AdminEventDomain;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.CorrelationDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.GoodsRankDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.GoodsStatusDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.MemberSummaryDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.OverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.PaymentSummaryDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.StoreRankDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.TodoDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.TradeDO;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatDayRepository;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatRealtimeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * BI 事件写入服务
 *
 * <p>MQ Consumer 统一入口: 业务事件 → 写实时宽表(补偿增量/流量)。
 * 宽表字段 = 查询展示字段, 事件落库时算好, 查询不碰事实表。</p>
 *
 * <p>{@code eventTime} 语义 = 业务真实发生时间(由事件 {@code occurredAt} 透传), 不再是消费时间。
 * 上游未携带(为 null)时退化为消费时间并告警, 保证 {@code event_time} 不为空
 * (归档按 {@code event_time < cutoff} 筛选, 空值将永远无法归档)。</p>
 *
 * <p>写入路由: 按 {@code eventTime} 计算业务日 —— 等于今天写实时宽表; 早于今天直接写对应日期的
 * 日宽表(迟到数据不污染当天实时口径, 也无需等归档); 晚于今天视为异常, 告警后丢弃。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminEventDomainImpl implements AdminEventDomain {

    private final StatRealtimeRepository realtimeRepo;
    private final StatDayRepository dayRepo;

    // ==================== 真实事件(已接 tag) ====================

    /** 支付成功(任何支付): OverviewDO.gmv/payOrderCount + PaymentSummaryDO.payAmount */
    @Override
    public void onPaySuccess(AccountEnum.Client client, Long userId, BigDecimal amount, LocalDateTime occurredAt) {
        OverviewDO overview = new OverviewDO();
        fillBase(overview, client, userId, BiEventType.ORDER_PAY, occurredAt);
        overview.setGmv(amount);
        overview.setPayOrderCount(1);
        writeEntity(overview);

        PaymentSummaryDO payment = new PaymentSummaryDO();
        fillBase(payment, client, userId, BiEventType.PAYMENT_PAY, occurredAt);
        payment.setPayAmount(amount);
        writeEntity(payment);
    }

    /** 商品订单支付成功: TradeDO + TodoDO + 排行 + CorrelationDO */
    @Override
    public void onGoodsPaySuccess(AccountEnum.Client client, Long userId, Long storeId, Long goodsId,
                                  BigDecimal amount, LocalDateTime occurredAt) {
        TradeDO trade = new TradeDO();
        fillBase(trade, client, userId, BiEventType.ORDER_PAY, occurredAt);
        trade.setAmount(amount);
        trade.setOnChainCount(0);
        writeEntity(trade);

        TodoDO todo = new TodoDO();
        fillBase(todo, client, userId, BiEventType.ORDER_PAY, occurredAt);
        todo.setWaitPayDelta(-1);
        todo.setWaitDeliveryDelta(1);
        writeEntity(todo);

        if (goodsId != null) {
            GoodsRankDO rank = new GoodsRankDO();
            fillBase(rank, client, userId, BiEventType.ORDER_PAY, occurredAt);
            rank.setGoodsId(goodsId);
            rank.setSalesCount(1);
            rank.setSalesAmount(amount);
            writeEntity(rank);
        }

        if (storeId != null) {
            StoreRankDO storeRank = new StoreRankDO();
            fillBase(storeRank, client, userId, BiEventType.ORDER_PAY, occurredAt);
            storeRank.setStoreId(storeId);
            storeRank.setSalesAmount(amount);
            writeEntity(storeRank);
        }

        CorrelationDO corr = new CorrelationDO();
        fillBase(corr, client, userId, BiEventType.ORDER_PAY, occurredAt);
        corr.setAmount(amount);
        corr.setOrderCount(1);
        corr.setOnChainCount(0);
        writeEntity(corr);
    }

    /** 退款通过: TodoDO(售后中+1) */
    @Override
    public void onRefundPass(AccountEnum.Client client, Long userId, BigDecimal refundAmount,
                             LocalDateTime occurredAt) {
        TodoDO todo = new TodoDO();
        fillBase(todo, client, userId, BiEventType.ORDER_REFUND, occurredAt);
        todo.setRefundingDelta(1);
        writeEntity(todo);
        log.info("退款通过: 金额 {}, 售后中+1", refundAmount);
    }

    // ==================== 待接入 tag(事件类 BiBizEvent 已定义) ====================

    /** 会员注册: MemberSummaryDO.memberCount+1 */
    @Override
    public void onMemberRegister(AccountEnum.Client client, Long memberId, String level,
                                 LocalDateTime occurredAt) {
        MemberSummaryDO member = new MemberSummaryDO();
        fillBase(member, client, memberId, BiEventType.MEMBER_REGISTER, occurredAt);
        member.setMemberCount(1);
        writeEntity(member);
        log.info("[BI] 会员注册: memberId={}, level={}", memberId, level);
    }

    /** 上链存证: OverviewDO.evidenceCount+1 + TradeDO.onChainCount+1 */
    @Override
    public void onEvidenceOnChain(AccountEnum.Client client, Long evidenceId, Long userId,
                                  LocalDateTime occurredAt) {
        OverviewDO overview = new OverviewDO();
        fillBase(overview, client, userId, BiEventType.EVIDENCE_ON_CHAIN, occurredAt);
        overview.setEvidenceCount(1);
        writeEntity(overview);

        TradeDO trade = new TradeDO();
        fillBase(trade, client, userId, BiEventType.EVIDENCE_ON_CHAIN, occurredAt);
        trade.setOnChainCount(1);
        writeEntity(trade);
        log.info("[BI] 上链存证: evidenceId={}, userId={}", evidenceId, userId);
    }

    /** 库存变更: TodoDO.stockWarnDelta/soldOutDelta(阈值 BiProperties.stockWarnRatio) */
    @Override
    public void onInventoryChange(AccountEnum.Client client, Long goodsId, Long storeId, String status,
                                  LocalDateTime occurredAt) {
        TodoDO todo = new TodoDO();
        fillBase(todo, client, null, BiEventType.INVENTORY_CHANGE, occurredAt);
        if ("SOLD_OUT".equals(status)) {
            todo.setSoldOutDelta(1);
        } else if ("WARN".equals(status)) {
            todo.setStockWarnDelta(1);
        }
        writeEntity(todo);
        log.info("[BI] 库存变更: goodsId={}, storeId={}, status={}", goodsId, storeId, status);
    }

    /** 商品状态变更: GoodsStatusDO.onShelfCount/offShelfCount */
    @Override
    public void onGoodsStatus(AccountEnum.Client client, Long goodsId, String status,
                              LocalDateTime occurredAt) {
        GoodsStatusDO goods = new GoodsStatusDO();
        fillBase(goods, client, null, BiEventType.GOODS_ONLINE, occurredAt);
        if ("ON_SHELF".equals(status)) {
            goods.setOnShelfCount(1);
        } else if ("OFF_SHELF".equals(status)) {
            goods.setOffShelfCount(1);
        }
        writeEntity(goods);
        log.info("[BI] 商品状态变更: goodsId={}, status={}", goodsId, status);
    }

    // ==================== 私有 ====================

    /**
     * 按业务日路由写入(实时宽表 / 日宽表)
     *
     * <p>{@code businessDate} 由记录自身 {@code eventTime} 计算:
     * 等于今天 → 写实时宽表; 早于今天 → 直接写日宽表(迟到数据落其真实业务日, 不等归档);
     * 晚于今天 → 可能为服务器时钟不一致, 告警日志后仍写入实时宽表。</p>
     */
    private void writeEntity(BIBaseDO entity) {
        LocalDate businessDate = entity.getEventTime().toLocalDate();
        LocalDate today = LocalDate.now();

        if (businessDate.equals(today)) {
            // 当天业务: 写实时宽表(供看板实时口径)
            realtimeRepo.insert(entity);
        } else if (businessDate.isBefore(today)) {
            // 迟到业务: 直接写对应业务日的日宽表, 不改写当天实时口径
            dayRepo.insert(entity, businessDate);
            log.info("[BI] 历史事件写入日表: table={}, businessDate={}, userId={}",
                    entity.getClass().getSimpleName(), businessDate, entity.getUserId());
        } else {
            realtimeRepo.insert(entity);
            // 未来时间: 可能为服务器时钟不一致, 记录告警后仍写入实时宽表
            log.warn("[BI] 事件 eventTime 为未来时间(可能时钟不一致), 仍写入实时宽表: table={}, eventTime={}, userId={}, eventType={}",
                    entity.getClass().getSimpleName(), entity.getEventTime(),
                    entity.getUserId(), entity.getEventType());
        }
    }

    /**
     * 公共字段填充
     *
     * @param occurredAt 业务真实发生时间; 为 null 时退化为消费时间并告警
     */
    private void fillBase(BIBaseDO entity, AccountEnum.Client client, Long userId, BiEventType eventType,
                          LocalDateTime occurredAt) {
        entity.setClient(client);
        entity.setUserId(userId);
        entity.setEventType(eventType);
        if (occurredAt == null) {
            log.warn("[BI] 事件未携带业务发生时间(occurredAt), 退化使用消费时间: client={}, eventType={}",
                    client, eventType);
            entity.setEventTime(LocalDateTime.now());
        } else {
            entity.setEventTime(occurredAt);
        }
    }
}
