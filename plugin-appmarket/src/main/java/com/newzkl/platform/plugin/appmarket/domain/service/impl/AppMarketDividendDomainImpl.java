package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.newzkl.platform.base.biz.finance.domain.cci.service.CciIncomeDomain;
import com.newzkl.platform.base.biz.finance.model.cci.req.CciIncomeConvertReq;
import com.newzkl.platform.base.biz.finance.model.cci.res.CciIncomeConvertRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketAccountApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketPurseApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppOrderRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketDividendBillRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketDividendUserBillRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketPerformanceRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketDividendDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketIdentityDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketTypeConfigDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAccountBriefDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketBaseConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketDividendBillDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketDividendUserBillDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketPerformanceSummaryDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketDividendBillQuery;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketDividendUserBillQuery;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketDividendUserBillRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 应用市场月度分红领域服务实现
 *
 * <p>月初一次性生成预结算快照: 平均分红取合伙人台账名单平分, 加权分红取业绩账按团队业绩占比分池;
 * 金额按最大余额法分到分, 已结算 / 已发起结算的账单不再重建</p>
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppMarketDividendDomainImpl implements AppMarketDividendDomain {

    /**
     * 业绩占比精度
     */
    private static final int SHARE_SCALE = 8;

    private final AppMarketTypeConfigDomain appMarketTypeConfigDomain;
    private final AppMarketIdentityDomain appMarketIdentityDomain;
    private final AppMarketPerformanceRepository appMarketPerformanceRepository;
    private final AppMarketAppOrderRepository appMarketAppOrderRepository;
    private final AppMarketDividendBillRepository appMarketDividendBillRepository;
    private final AppMarketDividendUserBillRepository appMarketDividendUserBillRepository;
    private final CciIncomeDomain cciIncomeDomain;
    private final AppMarketPurseApi appMarketPurseApi;
    private final AppMarketAccountApi appMarketAccountApi;

    /**
     * 生成指定应用类型与结算周期的预结算账单
     *
     * <p>参与人存在时即使分红池为 0 也快照人员明细与占比, 供结算调整营收后按快照权重重算</p>
     *
     * @param appType 应用类型
     * @param billMonth 结算周期 (yyyy-MM)
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void generate(AppMarketEnum.AppType appType, String billMonth) {
        AppMarketDividendBillDTO existing = appMarketDividendBillRepository.byAppTypeAndMonth(appType, billMonth);
        if (existing != null && existing.getState() != AppMarketEnum.DividendBillState.PRE_SETTLED) {
            log.info("[appmarket][dividend] 账单已流转, 跳过重建, appType={}, billMonth={}, state={}",
                    appType, billMonth, existing.getState());
            return;
        }
        if (existing != null && existing.getSettleTime() != null) {
            log.info("[appmarket][dividend] 账单已发起结算, 跳过重建, appType={}, billMonth={}", appType, billMonth);
            return;
        }
        AppMarketBaseConfig config = appMarketTypeConfigDomain.baseConfig(appType);
        if (config == null || config.getMonthlyDividendRatio() == null
                || config.getMonthlyDividendRatio().signum() <= 0) {
            log.info("[appmarket][dividend] 类型未配置月度分红, 跳过生成, appType={}, billMonth={}", appType, billMonth);
            return;
        }
        if (config.getDividendCondition() == null) {
            log.error("[appmarket][dividend] 分红比例大于 0 但分红条件缺失, 跳过生成, appType={}, billMonth={}",
                    appType, billMonth);
            return;
        }
        YearMonth month = YearMonth.parse(billMonth);
        LocalDateTime start = month.atDay(1).atStartOfDay();
        LocalDateTime end = month.plusMonths(1).atDay(1).atStartOfDay();
        Money projectRevenue = appMarketAppOrderRepository.sumGoodsAmount(appType, start, end);
        int settleOrderCount = appMarketAppOrderRepository.countOrders(appType, start, end);
        int settleGoodsCount = appMarketAppOrderRepository.listSpuIds(appType, start, end).size();
        Money pool = dividendPool(projectRevenue, config.getMonthlyDividendRatio());
        List<AppMarketDividendUserBillDTO> userBills = new ArrayList<>();
        Money totalSales = Money.ZERO;
        int participantCount;
        if (config.getDividendCondition() == AppMarketEnum.DividendCondition.PARTNER) {
            List<Long> partners = appMarketIdentityDomain.holderAccounts(
                    AppMarketEnum.RightsType.PARTNER_IDENTITY, end);
            participantCount = partners.size();
            if (participantCount > 0) {
                BigDecimal shareRatio = BigDecimal.ONE.divide(BigDecimal.valueOf(participantCount),
                        SHARE_SCALE, RoundingMode.HALF_UP);
                for (Long accountId : partners) {
                    userBills.add(userBill(appType, billMonth, accountId, Money.ZERO, Money.ZERO, Money.ZERO,
                            shareRatio));
                }
                if (pool.greaterThanZero()) {
                    Map<Long, Money> allocated = allocate(pool, userBills,
                            userBills.stream().map(row -> 1L).toList());
                    userBills.forEach(row -> row.setPreSettleAmount(
                            allocated.getOrDefault(row.getAccountId(), Money.ZERO)));
                }
            }
        } else {
            List<AppMarketPerformanceSummaryDTO> participants = appMarketPerformanceRepository
                    .summarize(appType, billMonth).stream()
                    .filter(summary -> summary.getAccountId() != null)
                    .filter(summary -> !Money.isNull(summary.getTeamAmount()) && summary.getTeamAmount().greaterThanZero())
                    .toList();
            participantCount = participants.size();
            totalSales = Money.sum(participants.stream().map(AppMarketPerformanceSummaryDTO::getTeamAmount).toList());
            if (participantCount > 0 && totalSales.greaterThanZero()) {
                for (AppMarketPerformanceSummaryDTO summary : participants) {
                    BigDecimal shareRatio = BigDecimal.valueOf(summary.getTeamAmount().getCent())
                            .divide(BigDecimal.valueOf(totalSales.getCent()), SHARE_SCALE, RoundingMode.HALF_UP);
                    userBills.add(userBill(appType, billMonth, summary.getAccountId(),
                            summary.getPersonalAmount(), summary.getDirectAmount(), summary.getTeamAmount(),
                            shareRatio));
                }
                if (pool.greaterThanZero()) {
                    Map<Long, Money> allocated = allocate(pool, userBills,
                            userBills.stream().map(row -> row.getTeamAmount().getCent()).toList());
                    userBills.forEach(row -> row.setPreSettleAmount(
                            allocated.getOrDefault(row.getAccountId(), Money.ZERO)));
                }
            }
        }
        AppMarketDividendBillDTO bill = existing == null ? new AppMarketDividendBillDTO() : existing;
        bill.setAppType(appType);
        bill.setBillMonth(billMonth);
        bill.setDividendRatio(config.getMonthlyDividendRatio());
        bill.setDividendCondition(config.getDividendCondition());
        bill.setDividendAwardName(config.getDividendAwardName());
        bill.setProjectRevenue(projectRevenue);
        bill.setSettleOrderCount(settleOrderCount);
        bill.setSettleGoodsCount(settleGoodsCount);
        bill.setPreSettleDividend(userBills.isEmpty() ? Money.ZERO : pool);
        bill.setTotalSalesAmount(totalSales);
        bill.setParticipantCount(participantCount);
        bill.setState(AppMarketEnum.DividendBillState.PRE_SETTLED);
        Long billId;
        if (existing == null) {
            billId = appMarketDividendBillRepository.save(bill);
        } else {
            appMarketDividendBillRepository.update(bill);
            billId = existing.getId();
            appMarketDividendUserBillRepository.deleteByBillId(billId);
        }
        if (!userBills.isEmpty()) {
            userBills.forEach(row -> row.setBillId(billId));
            appMarketDividendUserBillRepository.saveBatch(userBills);
        }
        log.info("[appmarket][dividend] 预结算账单生成完成, appType={}, billMonth={}, revenue={}, orders={}, "
                        + "goods={}, pool={}, participants={}, totalSales={}", appType, billMonth,
                projectRevenue.getAmount(), settleOrderCount, settleGoodsCount,
                bill.getPreSettleDividend().getAmount(), participantCount, totalSales.getAmount());
    }

    /**
     * 人工结算并按 CCI 一次性发放
     *
     * @param billId 账单ID
     * @param adjustedRevenue 调整后项目月营收, 未调整传 null
     */
    @Override
    @DistributedLock(key = "'appMarketDividend:' + #billId", waitTime = 10, leaseTime = 300)
    public void settle(Long billId, Money adjustedRevenue) {
        AppMarketDividendBillDTO bill = appMarketDividendBillRepository.get(billId);
        ThrowsException.isNull(bill, BaseErrorCode.CUSTOM, "账单不存在");
        ThrowsException.isTrue(bill.getState() == AppMarketEnum.DividendBillState.SETTLED,
                BaseErrorCode.CUSTOM, "账单已结算, 不可重复结算");
        ThrowsException.isTrue(bill.getBillMonth().compareTo(YearMonth.now().toString()) >= 0,
                BaseErrorCode.CUSTOM, "当月账单不可结算");
        Money revenue = Money.isNull(adjustedRevenue) ? billRevenue(bill) : adjustedRevenue;
        ThrowsException.isTrue(revenue.smallerThanZero(),
                BaseErrorCode.PARAM, "调整后项目月营收不能小于 0");
        ThrowsException.isTrue(bill.getSettleTime() != null && revenue.getCent() != billRevenue(bill).getCent(),
                BaseErrorCode.CUSTOM, "账单已发起结算, 不可更改调整营收");
        LocalDateTime now = LocalDateTime.now();
        appMarketDividendBillRepository.markSettleStart(billId, adjustedRevenue, now);
        List<AppMarketDividendUserBillDTO> userBills = appMarketDividendUserBillRepository.listByBillId(billId);
        Money actualPool = recalculateActualAmounts(bill, userBills, revenue);
        for (AppMarketDividendUserBillDTO userBill : userBills) {
            if (userBill.getStatus() == AppMarketEnum.PlanStatus.ISSUED) {
                continue;
            }
            try {
                issue(userBill, now);
            } catch (Exception e) {
                log.error("[appmarket][dividend] 分红发放失败, 保持待发放待重试, billId={}, userBillId={}, recordNo={}",
                        billId, userBill.getId(), userBill.getRecordNo(), e);
            }
        }
        boolean allIssued = appMarketDividendUserBillRepository.listByBillId(billId).stream()
                .allMatch(row -> row.getStatus() == AppMarketEnum.PlanStatus.ISSUED);
        if (!allIssued) {
            log.warn("[appmarket][dividend] 账单存在待发放人员, 保持未结算, billId={}", billId);
            return;
        }
        appMarketDividendBillRepository.markSettled(billId, actualPool, now);
        log.info("[appmarket][dividend] 账单结算完成, billId={}, actualPool={}, users={}",
                billId, actualPool.getAmount(), userBills.size());
    }

    /**
     * 分红账单分页
     *
     * @param query 查询条件
     * @return 账单分页, 按周期倒序
     */
    @Override
    public Page<AppMarketDividendBillDTO> pageBills(AppMarketDividendBillQuery query) {
        return appMarketDividendBillRepository.page(query);
    }

    /**
     * 分红人员明细分页
     *
     * @param query 查询条件
     * @return 人员明细分页, 含账号昵称与头像
     */
    @Override
    public Page<AppMarketDividendUserBillRes> pageUsers(AppMarketDividendUserBillQuery query) {
        ThrowsException.isNull(appMarketDividendBillRepository.get(query.getBillId()),
                BaseErrorCode.CUSTOM, "账单不存在");
        Page<AppMarketDividendUserBillRes> resPage = TransferUtils.transferPage(
                appMarketDividendUserBillRepository.pageByBillId(query), AppMarketDividendUserBillRes.class);
        resPage.getRecords().forEach(row -> {
            AppMarketAccountBriefDTO brief = appMarketAccountApi.accountBrief(row.getAccountId(),
                    AccountEnum.Client.USER);
            if (brief != null) {
                row.setNickname(brief.getNickname());
                row.setHead(brief.getHead());
            }
        });
        return resPage;
    }

    /**
     * 结算采用的营收: 已记录调整营收优先, 否则取统计营收
     *
     * @param bill 账单
     * @return 结算营收
     */
    private Money billRevenue(AppMarketDividendBillDTO bill) {
        return Money.isNull(bill.getAdjustedRevenue()) ? bill.getProjectRevenue() : bill.getAdjustedRevenue();
    }

    /**
     * 按快照权重重算人员实际结算金额并落库
     *
     * @param bill 账单
     * @param userBills 人员明细
     * @param revenue 参与计算的营收
     * @return 实际结算分红池, 无人员返回 0
     */
    private Money recalculateActualAmounts(AppMarketDividendBillDTO bill,
                                           List<AppMarketDividendUserBillDTO> userBills, Money revenue) {
        if (userBills.isEmpty()) {
            return Money.ZERO;
        }
        Money pool = dividendPool(revenue, bill.getDividendRatio());
        List<Long> weights = bill.getDividendCondition() == AppMarketEnum.DividendCondition.PARTNER
                ? userBills.stream().map(row -> 1L).toList()
                : userBills.stream()
                        .map(row -> Money.isNull(row.getTeamAmount()) ? 0L : row.getTeamAmount().getCent())
                        .toList();
        long totalWeight = weights.stream().mapToLong(Long::longValue).sum();
        if (!pool.greaterThanZero() || totalWeight <= 0) {
            for (AppMarketDividendUserBillDTO userBill : userBills) {
                appMarketDividendUserBillRepository.updateActualAmount(userBill.getId(), Money.ZERO);
                userBill.setActualSettleAmount(Money.ZERO);
            }
            return Money.ZERO;
        }
        Map<Long, Money> allocated = allocate(pool, userBills, weights);
        for (AppMarketDividendUserBillDTO userBill : userBills) {
            Money amount = allocated.getOrDefault(userBill.getAccountId(), Money.ZERO);
            appMarketDividendUserBillRepository.updateActualAmount(userBill.getId(), amount);
            userBill.setActualSettleAmount(amount);
        }
        return pool;
    }

    /**
     * 发放单人分红: 换算 CCI 并入账, 零金额直接置发
     *
     * @param userBill 人员明细
     * @param now 发放时点
     */
    private void issue(AppMarketDividendUserBillDTO userBill, LocalDateTime now) {
        Money amount = userBill.getActualSettleAmount();
        if (Money.isNull(amount) || !amount.greaterThanZero()) {
            appMarketDividendUserBillRepository.markIssued(userBill.getId(), now);
            return;
        }
        Money quantity = userBill.getCciQuantity();
        if (Money.isNull(quantity)) {
            CciIncomeConvertReq req = new CciIncomeConvertReq();
            req.setRecordNo(userBill.getRecordNo());
            req.setAmount(amount);
            req.setOccurredAt(now);
            CciIncomeConvertRes res = cciIncomeDomain.convert(req);
            quantity = Money.of(res.getQuantity());
            appMarketDividendUserBillRepository.updateCciResult(userBill.getId(), quantity, res.getUnitPrice());
            userBill.setCciQuantity(quantity);
        }
        if (quantity.greaterThanZero()) {
            appMarketPurseApi.purseAdd(userBill.getRecordNo(), userBill.getAccountId(),
                    PurseEnum.Type.CCI_COIN, PurseEnum.AlterType.APPMARKET_REWARD, quantity);
        }
        appMarketDividendUserBillRepository.markIssued(userBill.getId(), now);
    }

    /**
     * 组装人员明细快照
     *
     * @param appType 应用类型
     * @param billMonth 结算周期
     * @param accountId 归属人账号
     * @param personalAmount 个人业绩
     * @param directAmount 直推业绩
     * @param teamAmount 团队业绩
     * @param shareRatio 业绩占比
     * @return 人员明细
     */
    private AppMarketDividendUserBillDTO userBill(AppMarketEnum.AppType appType, String billMonth, Long accountId,
                                                  Money personalAmount, Money directAmount, Money teamAmount,
                                                  BigDecimal shareRatio) {
        AppMarketDividendUserBillDTO userBill = new AppMarketDividendUserBillDTO();
        userBill.setAppType(appType);
        userBill.setBillMonth(billMonth);
        userBill.setAccountId(accountId);
        userBill.setPersonalAmount(personalAmount);
        userBill.setDirectAmount(directAmount);
        userBill.setTeamAmount(teamAmount);
        userBill.setShareRatio(shareRatio);
        userBill.setPreSettleAmount(Money.ZERO);
        userBill.setRecordNo("AMD" + appType.getCode() + "-" + billMonth + "-" + accountId);
        userBill.setStatus(AppMarketEnum.PlanStatus.PENDING_ISSUE);
        return userBill;
    }

    /**
     * 计算分红池: 营收分 × 比例 ÷ 100, 严格向下取整到分
     *
     * <p>直接以分为单位做 BigDecimal 运算, 避免 double 与中间分位舍入导致多算 1 分</p>
     *
     * @param revenue 项目月营收
     * @param ratio 分红比例 (百分数)
     * @return 分红池
     */
    private Money dividendPool(Money revenue, BigDecimal ratio) {
        long cents = BigDecimal.valueOf(revenue.getCent())
                .multiply(ratio)
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR)
                .longValueExact();
        return Money.of(cents);
    }

    /**
     * 按权重用最大余额法把分红池分到分
     *
     * <p>先按权重向下取整, 剩余的分按小数余数降序逐分补足, 同余数按账号升序;
     * 分配结果合计等于分红池</p>
     *
     * @param pool 分红池
     * @param rows 人员明细
     * @param weights 各人权重 (合伙人为 1, 加权为团队业绩分)
     * @return 账号 → 分配金额
     */
    private Map<Long, Money> allocate(Money pool, List<AppMarketDividendUserBillDTO> rows, List<Long> weights) {
        long poolCents = pool.getCent();
        long totalWeight = weights.stream().mapToLong(Long::longValue).sum();
        if (poolCents <= 0 || totalWeight <= 0) {
            return Map.of();
        }
        long allocated = 0;
        List<Share> shares = new ArrayList<>(rows.size());
        for (int index = 0; index < rows.size(); index++) {
            BigDecimal exact = BigDecimal.valueOf(poolCents)
                    .multiply(BigDecimal.valueOf(weights.get(index)))
                    .divide(BigDecimal.valueOf(totalWeight), 10, RoundingMode.HALF_UP);
            long cents = exact.setScale(0, RoundingMode.FLOOR).longValueExact();
            shares.add(new Share(rows.get(index).getAccountId(), cents,
                    exact.subtract(BigDecimal.valueOf(cents))));
            allocated += cents;
        }
        Map<Long, Long> centsByAccount = new HashMap<>();
        for (Share share : shares) {
            centsByAccount.put(share.accountId(), share.cents());
        }
        long remaining = poolCents - allocated;
        List<Share> ranked = shares.stream()
                .sorted(Comparator.comparing(Share::remainder).reversed().thenComparing(Share::accountId))
                .toList();
        for (int index = 0; index < remaining; index++) {
            centsByAccount.merge(ranked.get(index).accountId(), 1L, Long::sum);
        }
        Map<Long, Money> amounts = new HashMap<>();
        for (AppMarketDividendUserBillDTO row : rows) {
            amounts.put(row.getAccountId(), Money.of(centsByAccount.get(row.getAccountId())));
        }
        return amounts;
    }

    /**
     * 单人分配中间结果
     *
     * @param accountId 归属人账号
     * @param cents 向下取整后的分金额
     * @param remainder 小数余数
     */
    private record Share(Long accountId, long cents, BigDecimal remainder) {
    }
}
