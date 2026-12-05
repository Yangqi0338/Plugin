package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.finance.domain.cci.service.CciIncomeDomain;
import com.newzkl.platform.base.biz.finance.model.cci.req.CciIncomeConvertReq;
import com.newzkl.platform.base.biz.finance.model.cci.res.CciIncomeConvertRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketPurseApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketRewardPlanRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketRewardIssueDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardPlanDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.CciRewardInstallment;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 应用市场奖励发放领域服务实现
 *
 * <p>三层幂等: 计划条件置已发放、CCI 换算记录号、钱包业务单号; CCI 换算结果先落计划行,
 * 入账失败重试复用已落库数量与单价, 不二次改价</p>
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppMarketRewardIssueDomainImpl implements AppMarketRewardIssueDomain {

    private final AppMarketRewardPlanRepository appMarketRewardPlanRepository;
    private final AppMarketPurseApi appMarketPurseApi;
    private final CciIncomeDomain cciIncomeDomain;

    /**
     * 发放订单下已到期的待发放计划
     *
     * <p>逐笔隔离异常, 单笔失败仅记录错误日志, 不影响其他计划</p>
     *
     * @param orderId 订单主键
     * @return 本次发放成功的计划数
     */
    @Override
    public int issueDueByOrder(Long orderId) {
        List<AppMarketRewardPlanDTO> plans = appMarketRewardPlanRepository.listDueByOrderId(orderId, LocalDateTime.now());
        int issued = 0;
        for (AppMarketRewardPlanDTO plan : plans) {
            try {
                if (issue(plan)) {
                    issued++;
                }
            } catch (Exception e) {
                log.error("[appmarket][reward] 计划发放失败, 保持待发放待任务重试, planId={}, recordNo={}",
                        plan.getId(), plan.getRecordNo(), e);
            }
        }
        return issued;
    }

    /**
     * 发放单笔计划
     *
     * @param plan 待发放计划
     * @return 本次发放成功返回 true, 已发放或并发已处理返回 false
     */
    @Override
    public boolean issue(AppMarketRewardPlanDTO plan) {
        if (plan.getStatus() == AppMarketEnum.PlanStatus.ISSUED) {
            return false;
        }
        LocalDateTime issuedTime = LocalDateTime.now();
        if (plan.getRewardKind() == AppMarketEnum.RewardKind.JINDOU) {
            if (plan.getInstallmentAmount().greaterThanZero()) {
                appMarketPurseApi.purseAdd(plan.getRecordNo(), plan.getBenefitAccountId(),
                        PurseEnum.Type.BALANCE, PurseEnum.AlterType.APPMARKET_REWARD, plan.getInstallmentAmount());
            }
        } else {
            Money quantity = plan.getCciQuantity();
            if (Money.isNull(quantity)) {
                quantity = convertCci(plan, issuedTime);
                plan.setCciQuantity(quantity);
            }
            if (quantity.greaterThanZero()) {
                appMarketPurseApi.purseAdd(plan.getRecordNo(), plan.getBenefitAccountId(),
                        PurseEnum.Type.CCI_COIN, PurseEnum.AlterType.APPMARKET_REWARD, quantity);
            }
        }
        if (!appMarketRewardPlanRepository.markIssued(plan.getId(), issuedTime)) {
            return false;
        }
        advanceNextDue(plan, issuedTime);
        return true;
    }

    /**
     * 调用 CCI 换算并把数量与单价落计划行
     *
     * @param plan 待发放计划
     * @param occurredAt 发放时点
     * @return 换算数量, 本笔金额为零返回零
     */
    private Money convertCci(AppMarketRewardPlanDTO plan, LocalDateTime occurredAt) {
        if (!plan.getInstallmentAmount().greaterThanZero()) {
            return Money.ZERO;
        }
        CciIncomeConvertReq req = new CciIncomeConvertReq();
        req.setRecordNo(plan.getRecordNo());
        req.setAmount(plan.getInstallmentAmount());
        req.setOccurredAt(occurredAt);
        CciIncomeConvertRes res = cciIncomeDomain.convert(req);
        Money quantity = Money.of(res.getQuantity());
        appMarketRewardPlanRepository.updateCciResult(plan.getId(), quantity, res.getUnitPrice());
        plan.setCciUnitPrice(res.getUnitPrice());
        return quantity;
    }

    /**
     * 推算下一笔到期时间: 上一笔实际发放时间 + 该笔延迟天数
     *
     * @param plan 已发放计划
     * @param issuedTime 实际发放时间
     */
    private void advanceNextDue(AppMarketRewardPlanDTO plan, LocalDateTime issuedTime) {
        AppMarketRewardPlanDTO next = appMarketRewardPlanRepository.getNextPlan(plan);
        if (next == null) {
            return;
        }
        appMarketRewardPlanRepository.updateDueTime(next.getId(), issuedTime.plusDays(resolveDelayDays(plan, next.getSeq())));
    }

    /**
     * 解析指定笔次的延迟天数
     *
     * @param plan 已发放计划
     * @param seq 下一笔笔次
     * @return 延迟天数, 快照缺失返回 0
     */
    private int resolveDelayDays(AppMarketRewardPlanDTO plan, Integer seq) {
        if (plan.getRuleSnapshot() == null || CollUtil.isEmpty(plan.getRuleSnapshot().getCciRules())) {
            return 0;
        }
        for (CciRewardInstallment rule : plan.getRuleSnapshot().getCciRules()) {
            if (seq.equals(rule.getSeq()) && rule.getDelayDays() != null) {
                return rule.getDelayDays();
            }
        }
        return 0;
    }
}
