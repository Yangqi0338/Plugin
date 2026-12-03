package com.newzkl.platform.plugin.activity.domain.service.impl;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.AccountRpcVO;
import com.newzkl.platform.base.common.ddd.facade.CciActivityConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciActivityMonthBillRepository;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciActivityMonthUserBillRepository;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciActivityOrderRelationRepository;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityMonthBillDomain;
import com.newzkl.platform.plugin.activity.model.dto.*;
import com.newzkl.platform.plugin.activity.model.query.CciActivityMonthBillQuery;
import com.newzkl.platform.plugin.activity.model.query.CciBillOrderQuery;
import com.newzkl.platform.plugin.activity.model.query.CciBillUserQuery;
import com.newzkl.platform.plugin.activity.model.res.CciBillOrderRes;
import com.newzkl.platform.plugin.activity.model.res.CciBillSettleInfoRes;
import com.newzkl.platform.plugin.activity.model.res.CciBillUserRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;

/**
 * CCI 活动月账单领域服务实现
 *
 * <p>实时累加采用增量 upsert: 支付首绑事件按增量累加当月账单 (订单数 +1, 人数/商品数窗口去重,
 * 营收累加商品金额), 非幂等由关联绑定层首建守卫挡重复事件, 竞态少量重复由月度任务重算回填纠正;
 * 月度任务游标分批累计个人/直推业绩后按占比落个人结算行并重算回填汇总列;
 * 当月周期刷新只回填账单汇总列不落个人结算行, 用户账单由下月 1 号月度结算任务生成</p>
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CciActivityMonthBillDomainImpl implements CciActivityMonthBillDomain {

    /**
     * 账单活动类型 (当前仅 CCI 分销, 与结算周期组成联合唯一键)
     */
    static final CciActivityEnum.ActivityType ACTIVITY_TYPE = CciActivityEnum.ActivityType.CCI;

    /**
     * 月度任务游标分批扫描批大小
     */
    static final int SCAN_BATCH = 500;

    private final CciActivityMonthBillRepository cciActivityMonthBillRepository;
    private final CciActivityMonthUserBillRepository cciActivityMonthUserBillRepository;
    private final CciActivityOrderRelationRepository cciActivityOrderRelationRepository;
    private final PlatformTransactionManager transactionManager;
    private final AccountApi accountApi;
    private final DictApi dictApi;
    private final PurseApi purseApi;
    private final com.newzkl.platform.base.biz.auth.domain.adapt.api.AccountApi bizAuthAccountApi;

    @Override
    public void accumulateOnBind(CciActivityOrderRelationDTO relation, LocalDateTime bindTime) {
        if (bindTime == null || relation == null || relation.getOrderId() == null) {
            return;
        }
        YearMonth month = YearMonth.from(bindTime);
        String billMonth = month.toString();
        LocalDateTime start = month.atDay(1).atStartOfDay();
        LocalDateTime end = month.plusMonths(1).atDay(1).atStartOfDay();
        Long orderId = relation.getOrderId();
        // 人数/商品数按窗口内是否已出现去重累加 (当前订单关联行已落库, 按订单ID排除自身);
        // 并发双首单同竞态会重复计数, 由月度任务重算回填纠正
        int userDelta = relation.getReporterAccountId() == null ? 0
                : (cciActivityOrderRelationRepository.existsBuyerInWindow(start, end, orderId, relation.getReporterAccountId()) > 0 ? 0 : 1);
        int goodsDelta = relation.getSpuId() == null ? 0
                : (cciActivityOrderRelationRepository.existsSpuInWindow(start, end, orderId, relation.getSpuId()) > 0 ? 0 : 1);
        Money revenueDelta = Money.isNull(relation.getGoodsAmount()) ? Money.ZERO : relation.getGoodsAmount();
        cciActivityMonthBillRepository.accumulateBindDelta(billMonth, ACTIVITY_TYPE, 1, goodsDelta, userDelta, revenueDelta);
    }

    @Override
    public int advanceMonthBill(String billMonth) {
        CciActivityMonthBillDTO bill = cciActivityMonthBillRepository.byMonthAndType(billMonth, ACTIVITY_TYPE);
        if (bill == null) {
            log.info("CCI月账单月度任务空跑: 周期无订单无账单行, billMonth={}", billMonth);
            return 0;
        }
        if (bill.getState() == CciActivityEnum.BillState.SETTLED) {
            // 已结算账单资金已发, 整周期跳过不覆盖 (重跑幂等红线)
            log.info("CCI月账单月度任务跳过: 账单已结算, billMonth={}", billMonth);
            return 0;
        }
        YearMonth month = YearMonth.parse(billMonth);
        LocalDateTime start = month.atDay(1).atStartOfDay();
        LocalDateTime end = month.plusMonths(1).atDay(1).atStartOfDay();
        Map<Long, Money> personalMap = new HashMap<>();
        Map<Long, Money> directMap = new HashMap<>();
        scanWindowRevenue(start, end, personalMap, directMap);
        if (personalMap.isEmpty()) {
            log.info("CCI月账单月度任务空跑: 周期无有效营收行, billMonth={}", billMonth);
            return 0;
        }
        return settleUserRows(billMonth, bill.getId(), start, end, personalMap, directMap);
    }

    @Override
    public int refreshBillSummary(String billMonth) {
        CciActivityMonthBillDTO bill = cciActivityMonthBillRepository.byMonthAndType(billMonth, ACTIVITY_TYPE);
        if (bill == null) {
            log.info("CCI月账单当月刷新空跑: 周期无订单无账单行, billMonth={}", billMonth);
            return 0;
        }
        if (bill.getState() == CciActivityEnum.BillState.SETTLED) {
            // 已结算账单资金已发, 整周期跳过不覆盖 (重跑幂等红线)
            log.info("CCI月账单当月刷新跳过: 账单已结算, billMonth={}", billMonth);
            return 0;
        }
        YearMonth month = YearMonth.parse(billMonth);
        LocalDateTime start = month.atDay(1).atStartOfDay();
        LocalDateTime end = month.plusMonths(1).atDay(1).atStartOfDay();
        Map<Long, Money> personalMap = new HashMap<>();
        Map<Long, Money> directMap = new HashMap<>();
        scanWindowRevenue(start, end, personalMap, directMap);
        if (personalMap.isEmpty()) {
            log.info("CCI月账单当月刷新空跑: 周期无有效营收行, billMonth={}", billMonth);
            return 0;
        }
        return backfillSummary(billMonth, start, end, personalMap, directMap);
    }

    /**
     * 游标分批扫描结算窗口营收行, 累计下单人个人业绩与其直接上级直推业绩
     *
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @param personalMap 下单人个人业绩累计 (出参)
     * @param directMap 直接上级直推业绩累计 (出参)
     */
    private void scanWindowRevenue(LocalDateTime start, LocalDateTime end,
                                   Map<Long, Money> personalMap, Map<Long, Money> directMap) {
        Map<Long, Long> parentCache = new HashMap<>();
        long lastOrderId = 0L;
        while (true) {
            List<CciMonthRevenueRowDTO> batch = cciActivityOrderRelationRepository.listRevenueWindow(start, end, lastOrderId, SCAN_BATCH);
            if (batch.isEmpty()) {
                break;
            }
            for (CciMonthRevenueRowDTO row : batch) {
                Long buyer = row.getReporterAccountId();
                Money amount = Money.of(row.getGoodsAmount());
                if (buyer == null || Money.isNull(amount)) {
                    continue;
                }
                personalMap.merge(buyer, amount, (a, b) -> a.add(b));
                Long parent = parentCache.computeIfAbsent(buyer, this::directParent);
                if (parent != null) {
                    // 无树/链断用户跳过直推业绩, 不补历史 (FB-013 口径)
                    directMap.merge(parent, amount, (a, b) -> a.add(b));
                }
            }
            lastOrderId = batch.get(batch.size() - 1).getOrderId();
            if (batch.size() < SCAN_BATCH) {
                break;
            }
        }
    }

    /**
     * 落个人结算行并回填账单分红参数
     *
     * <p>团队业绩 = 个人 + 直推 (归属人 = 下单人 ∪ 其直接上级), 月总销售业绩 = Σ团队业绩;
     * 占比与预结算CCI分母为 0 守卫按 0 落; 行 upsert 重算覆盖 (统计列非资金, 可覆盖);
     * 落库段 (批量 upsert + 汇总回填) 事务原子, 段内重读账单二次确认仍待结算,
     * 结算并发先完成则整段跳过 (已结算账单个人行不新增不覆盖)</p>
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @param billId 所属月账单ID (个人结算行关联账单行落值)
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @param personalMap 下单人个人业绩累计
     * @param directMap 直接上级直推业绩累计
     * @return 落库个人结算行数
     */
    private int settleUserRows(String billMonth, Long billId, LocalDateTime start, LocalDateTime end,
                               Map<Long, Money> personalMap, Map<Long, Money> directMap) {
        Map<Long, Money> teamMap = buildTeamMap(personalMap, directMap);
        Money totalSales = Money.sum(teamMap.values());
        BigDecimal dividendRatio = loadDividendRatio();
        Money preSettleDividend = billProjectRevenue(start, end).percent(dividendRatio.doubleValue());
        // 落库段事务原子: 个人结算行批量 upsert 与账单汇总回填同事务, 任一失败全回滚
        // (同类私有调用, @Transactional 会被 this 调用绕过代理, 走编程式事务)
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        Integer count = transactionTemplate.execute(status -> {
            // 落库段重读账单二次确认仍待结算: 扫描段耗时与结算并发, 结算先完成则整段跳过
            // (个人行不新增不覆盖, 已结算账单资金口径冻结)
            CciActivityMonthBillDTO latest = cciActivityMonthBillRepository.byMonthAndType(billMonth, ACTIVITY_TYPE);
            if (latest == null || latest.getState() != CciActivityEnum.BillState.WAIT_SETTLE) {
                log.info("CCI月账单落库段跳过: 账单已流转 (缺失或已结算), billMonth={}", billMonth);
                return 0;
            }
            int rows = 0;
            for (Map.Entry<Long, Money> entry : teamMap.entrySet()) {
                BigDecimal teamRatio = totalSales.getAmount().signum() == 0 ? BigDecimal.ZERO
                        : entry.getValue().getAmount().divide(totalSales.getAmount(), 4, RoundingMode.HALF_UP);
                Money preSettleCci = Money.of(preSettleDividend.getAmount().multiply(teamRatio).setScale(2, RoundingMode.HALF_UP));
                upsertUserRow(billMonth, billId, entry.getKey(), personalMap.getOrDefault(entry.getKey(), Money.ZERO),
                        directMap.getOrDefault(entry.getKey(), Money.ZERO), entry.getValue(), teamRatio, preSettleCci);
                rows++;
            }
            // 回填账单行: 汇总列重算 (纠正实时累加竞态误差) + 销售总业绩/预结算分红快照
            refreshSummaryColumns(billMonth, start, end, preSettleDividend, totalSales);
            return rows;
        });
        return count == null ? 0 : count;
    }

    /**
     * 回填账单汇总行 (当月刷新专用, 只刷汇总列, 不落个人结算行)
     *
     * <p>销售总业绩 = Σ团队业绩 (个人 + 直推), 与个人结算行落库段同一口径;
     * 落库段事务原子 (同类私有调用, @Transactional 会被 this 调用绕过代理, 走编程式事务),
     * 段内重读账单二次确认仍待结算, 已结算则整段跳过 (资金口径冻结)</p>
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @param personalMap 下单人个人业绩累计
     * @param directMap 直接上级直推业绩累计
     * @return 回填完成标记 (0 = 账单已流转跳过)
     */
    private int backfillSummary(String billMonth, LocalDateTime start, LocalDateTime end,
                                Map<Long, Money> personalMap, Map<Long, Money> directMap) {
        Map<Long, Money> teamMap = buildTeamMap(personalMap, directMap);
        Money totalSales = Money.sum(teamMap.values());
        BigDecimal dividendRatio = loadDividendRatio();
        Money preSettleDividend = billProjectRevenue(start, end).percent(dividendRatio.doubleValue());
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        Integer done = transactionTemplate.execute(status -> {
            CciActivityMonthBillDTO latest = cciActivityMonthBillRepository.byMonthAndType(billMonth, ACTIVITY_TYPE);
            if (latest == null || latest.getState() != CciActivityEnum.BillState.WAIT_SETTLE) {
                log.info("CCI月账单汇总回填跳过: 账单已流转 (缺失或已结算), billMonth={}", billMonth);
                return 0;
            }
            refreshSummaryColumns(billMonth, start, end, preSettleDividend, totalSales);
            return 1;
        });
        return done == null ? 0 : done;
    }

    /**
     * 汇总列回填: 订单数/商品数/人数/项目月营收重算与销售总业绩/预结算分红快照
     *
     * <p>分红比例不落库 (未结算账单按当前配置实时取, 结算时才落快照);
     * 须在待结算守卫的事务段内调用 (仓库层 update 亦带 state=WAIT_SETTLE 条件)</p>
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @param preSettleDividend 预结算分红 (项目月营收 × 分红比例)
     * @param totalSales 月总销售业绩 (Σ团队业绩)
     */
    private void refreshSummaryColumns(String billMonth, LocalDateTime start, LocalDateTime end,
                                       Money preSettleDividend, Money totalSales) {
        CciMonthAggregationDTO agg = cciActivityOrderRelationRepository.aggregateByWindow(start, end);
        cciActivityMonthBillRepository.refreshAggregation(billMonth, ACTIVITY_TYPE, agg.getOrderCount(),
                agg.getGoodsCount(), agg.getUserCount(), Money.of(agg.getGoodsAmountTotal()));
        cciActivityMonthBillRepository.fillDividend(billMonth, ACTIVITY_TYPE, preSettleDividend, totalSales);
    }

    /**
     * 汇总团队业绩: 归属人 = 下单人 ∪ 其直接上级, 团队业绩 = 个人 + 直推
     *
     * @param personalMap 下单人个人业绩累计
     * @param directMap 直接上级直推业绩累计
     * @return 归属人团队业绩映射
     */
    private Map<Long, Money> buildTeamMap(Map<Long, Money> personalMap, Map<Long, Money> directMap) {
        Set<Long> accountIds = new HashSet<>(personalMap.keySet());
        accountIds.addAll(directMap.keySet());
        Map<Long, Money> teamMap = new HashMap<>();
        for (Long accountId : accountIds) {
            teamMap.put(accountId, Money.add(personalMap.getOrDefault(accountId, Money.ZERO),
                    directMap.getOrDefault(accountId, Money.ZERO)));
        }
        return teamMap;
    }

    /**
     * 个人结算行 upsert (月度任务持分布式锁单实例执行, 无并发首建竞态)
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @param billId 所属月账单ID
     * @param accountId 账号ID
     * @param personalAmount 个人业绩
     * @param directAmount 直推业绩
     * @param teamAmount 团队业绩
     * @param teamRatio 团队业绩占比
     * @param preSettleCci 预结算CCI
     */
    private void upsertUserRow(String billMonth, Long billId, Long accountId, Money personalAmount, Money directAmount,
                               Money teamAmount, BigDecimal teamRatio, Money preSettleCci) {
        if (cciActivityMonthUserBillRepository.byBillMonthAndAccountId(billMonth, accountId) != null) {
            cciActivityMonthUserBillRepository.updateStat(billMonth, accountId, personalAmount, directAmount,
                    teamAmount, teamRatio, preSettleCci);
            return;
        }
        CciActivityMonthUserBillDTO dto = new CciActivityMonthUserBillDTO();
        dto.setBillId(billId);
        dto.setBillMonth(billMonth);
        dto.setAccountId(accountId);
        dto.setPersonalAmount(personalAmount);
        dto.setDirectAmount(directAmount);
        dto.setTeamAmount(teamAmount);
        dto.setTeamRatio(teamRatio);
        dto.setPreSettleCci(preSettleCci);
        cciActivityMonthUserBillRepository.create(dto);
    }

    /**
     * 读账单窗口项目月营收
     *
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @return 项目月营收
     */
    private Money billProjectRevenue(LocalDateTime start, LocalDateTime end) {
        return Money.of(cciActivityOrderRelationRepository.aggregateByWindow(start, end).getGoodsAmountTotal());
    }

    /**
     * 查账号直接邀请人
     *
     * @param accountId 账号ID
     * @return 直接邀请人账号ID, 无树/链断返回 null
     */
    private Long directParent(Long accountId) {
        List<Long> chain = accountApi.ancestorChain(accountId, 1);
        return chain.isEmpty() ? null : chain.get(0);
    }

    @Override
    public CciBillSettleInfoRes settleInfo(Long billId) {
        CciActivityMonthBillDTO bill = requireWaitSettleBill(billId);
        CciBillSettleInfoRes res = new CciBillSettleInfoRes();
        res.setBillMonth(bill.getBillMonth());
        res.setDividendRatio(loadDividendRatio());
        res.setProjectRevenue(bill.getProjectRevenue());
        res.setPreSettleDividend(bill.getPreSettleDividend());
        return res;
    }

    @Override
    @DistributedLock(key = "'cciBillSettle:' + #billId", waitTime = 10, leaseTime = 300)
    public void settle(Long billId, Money adjustedRevenue) {
        CciActivityMonthBillDTO bill = requireWaitSettleBill(billId);
        String billMonth = bill.getBillMonth();
        // 当月不给结算: 结算周期须早于当前月 (yyyy-MM 字典序即时间序)
        ThrowsException.isTrue(billMonth.compareTo(YearMonth.now().toString()) >= 0,
                BaseErrorCode.CUSTOM, "当月账单不可结算");
        List<CciActivityMonthUserBillDTO> users = cciActivityMonthUserBillRepository.listByBillMonth(billMonth);
        // 兜底1: 有营收但个人行缺失 → 锁内自动补跑月度任务 (重算覆盖, 口径最新), 补跑后仍缺失才拦
        if (users.isEmpty() && bill.getProjectRevenue().greaterThanZero()) {
            advanceMonthBill(billMonth);
            users = cciActivityMonthUserBillRepository.listByBillMonth(billMonth);
            ThrowsException.isTrue(users.isEmpty(),
                    BaseErrorCode.CUSTOM, "个人结算记录生成失败, 请检查月度结算任务日志");
        }
        // 兜底2: 对账守卫 — Σ个人行团队业绩 = 账单销售总业绩, 个人行过时/缺行/脏数据拦下人工确认, 防止按旧口径分钱
        if (!users.isEmpty()) {
            Money teamSum = Money.sum(users.stream()
                    .map(u -> u.getTeamAmount() == null ? Money.ZERO : u.getTeamAmount()).toList());
            CciActivityMonthBillDTO latest = cciActivityMonthBillRepository.byId(billId);
            Money totalSales = latest == null ? null : latest.getTotalSalesAmount();
            ThrowsException.isTrue(totalSales == null || Money.isNull(totalSales)
                            || teamSum.getAmount().compareTo(totalSales.getAmount()) != 0,
                    BaseErrorCode.CUSTOM, "个人结算行与账单销售总业绩不一致, 请重跑月度结算任务后再结算");
        }
        // 结算计算取当前配置比例 (未结算账单不落比例快照, 结算时点才落库)
        BigDecimal ratio = loadDividendRatio();
        Money actualSettleDividend = adjustedRevenue.percent(ratio.doubleValue());
        fillSettleRows(billMonth, users, adjustedRevenue, ratio);
        creditUserRows(billMonth, users);
        // 全部入账成功后落账单已结算 (比例快照/条件更新, 并发第二次更新 0 行)
        cciActivityMonthBillRepository.markSettled(billMonth, ACTIVITY_TYPE, ratio, adjustedRevenue, actualSettleDividend, LocalDateTime.now());
        log.info("CCI月账单结算完成: billId={}, billMonth={}, adjustedRevenue={}, actualSettleDividend={}, 人数={}",
                billId, billMonth, adjustedRevenue.getAmount(), actualSettleDividend.getAmount(), users.size());
    }

    /**
     * 取结算单 (不存在抛业务异常)
     *
     * @param billId 结算单ID (账单行主键)
     * @return 账单数据
     */
    private CciActivityMonthBillDTO requireBill(Long billId) {
        CciActivityMonthBillDTO bill = cciActivityMonthBillRepository.byId(billId);
        ThrowsException.isTrue(bill == null, BaseErrorCode.CUSTOM, "账单不存在");
        return bill;
    }

    /**
     * 取待结算账单 (不存在或已结算抛业务异常)
     *
     * @param billId 结算单ID (账单行主键)
     * @return 待结算账单数据
     */
    private CciActivityMonthBillDTO requireWaitSettleBill(Long billId) {
        CciActivityMonthBillDTO bill = requireBill(billId);
        ThrowsException.isTrue(bill.getState() != CciActivityEnum.BillState.WAIT_SETTLE,
                BaseErrorCode.CUSTOM, "账单已结算, 不可重复结算");
        return bill;
    }

    /**
     * 逐人回填实际结算CCI并置待入账
     *
     * <p>实际结算CCI = 调整后最终值 × 快照比例 × 团队业绩占比 (分摊不强制合计=实际结算分红);
     * 占比空值按 0 兜底, 已有入账痕迹的行同样重写 (重试场景值确定幂等);
     * 回填段事务原子 (同类私有调用, @Transactional 会被 this 调用绕过代理, 走编程式事务);
     * 钱包入账在事务外按 bizNo 幂等续跑</p>
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @param users 个人结算行集
     * @param adjustedRevenue 调整项目月营收
     * @param ratio 快照分红比例 (百分数)
     */
    private void fillSettleRows(String billMonth, List<CciActivityMonthUserBillDTO> users,
                                Money adjustedRevenue, BigDecimal ratio) {
        // 回填段事务原子: 逐人实际结算CCI回填同事务, 任一失败全回滚
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        transactionTemplate.execute(status -> {
            for (CciActivityMonthUserBillDTO user : users) {
                BigDecimal share = user.getTeamRatio() == null ? BigDecimal.ZERO : user.getTeamRatio();
                Money actualCci = Money.of(adjustedRevenue.getAmount()
                        .multiply(ratio.movePointLeft(2)).multiply(share).setScale(2, RoundingMode.HALF_UP));
                cciActivityMonthUserBillRepository.fillSettle(billMonth, user.getAccountId(), actualCci);
                // 同步回写内存对象, 供入账环节取金额 (落库与入账共用同一计算结果)
                user.setActualSettleCci(actualCci);
            }
            return true;
        });
    }

    /**
     * 逐人钱包入账并标记已入账
     *
     * <p>入账不在事务内, 钱包按 bizNo=BILL:{billMonth}:{accountId} 幂等; 单条失败抛错终止,
     * 账单保持待结算, 重试时已入账 (ENTERED) 行跳过, 待入账行因 bizNo 幂等不重复入账</p>
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @param users 个人结算行集
     */
    private void creditUserRows(String billMonth, List<CciActivityMonthUserBillDTO> users) {
        for (CciActivityMonthUserBillDTO user : users) {
            if (user.getEntryState() == CciActivityEnum.CommissionState.ENTERED) {
                continue;
            }
            String bizNo = "BILL:" + billMonth + ":" + user.getAccountId();
            purseApi.purseAdd(bizNo, user.getAccountId(), PurseEnum.Type.CCI,
                    PurseEnum.AlterType.COMMISSION, user.getActualSettleCci());
            cciActivityMonthUserBillRepository.markEntered(billMonth, user.getAccountId());
        }
    }

    /**
     * 读字典月度分红比例
     *
     * <p>字典码 {@link DictEnum.Key#CCI_ACTIVITY_CONFIG} (1015); 字典未配置/解析失败时按 0 兜底,
     * 保证任务不因配置缺失失败</p>
     *
     * @return 月度分红比例 (百分数), 兜底 0
     */
    private BigDecimal loadDividendRatio() {
        try {
            String value = dictApi.get(DictEnum.Key.CCI_ACTIVITY_CONFIG.getCode());
            if (value != null && !value.isEmpty()) {
                BigDecimal ratio = JSONUtil.toBean(value, CciActivityConfigVO.class).getMonthlyDividendRatio();
                if (ratio != null) {
                    return ratio;
                }
            }
        } catch (Exception e) {
            log.warn("[market][cci] 字典 CCI 活动配置解析失败, 月度分红比例按 0 兜底", e);
        }
        return BigDecimal.ZERO;
    }

    @Override
    public Page<CciActivityMonthBillDTO> pageBills(CciActivityMonthBillQuery query) {
        Page<CciActivityMonthBillDTO> page = cciActivityMonthBillRepository.pageBill(query);
        // 未结算行不落比例快照, 列表展示按当前配置实时补齐 (整页只读一次配置)
        BigDecimal configRatio = loadDividendRatio();
        page.getRecords().forEach(bill -> {
            if (bill.getState() == CciActivityEnum.BillState.WAIT_SETTLE && bill.getDividendRatio() == null) {
                bill.setDividendRatio(configRatio);
            }
        });
        return page;
    }

    @Override
    public Page<CciBillUserRes> pageUsers(CciBillUserQuery query) {
        requireBill(query.getBillId());
        Page<CciActivityMonthUserBillDTO> page = cciActivityMonthUserBillRepository.pageUser(query);
        Page<CciBillUserRes> resPage = TransferUtils.transferPage(page, CciBillUserRes.class);
        resPage.getRecords().forEach(item -> {
            AccountRpcVO account = accountInfo(item.getAccountId());
            if (account != null) {
                item.setNickname(account.getNickname());
                item.setHead(account.getHead());
            }
        });
        return resPage;
    }

    @Override
    public Page<CciBillOrderRes> pageOrders(CciBillOrderQuery query) {
        CciActivityMonthBillDTO bill = requireBill(query.getBillId());
        YearMonth month = YearMonth.parse(bill.getBillMonth());
        Page<CciActivityOrderRelationDTO> page = cciActivityOrderRelationRepository.pageOrder(query,
                month.atDay(1).atStartOfDay(), month.plusMonths(1).atDay(1).atStartOfDay());
        Page<CciBillOrderRes> resPage = TransferUtils.transferPage(page, CciBillOrderRes.class);
        resPage.getRecords().forEach(item -> {
            AccountRpcVO account = accountInfo(item.getReporterAccountId());
            if (account != null) {
                item.setNickname(account.getNickname());
            }
        });
        return resPage;
    }

    /**
     * 查 C 端账号信息 (昵称/头像补齐)
     *
     * @param accountId 账号ID
     * @return 账号数据, 不存在返回 null
     */
    private AccountRpcVO accountInfo(Long accountId) {
        return bizAuthAccountApi.account(AccountEnum.Client.USER, accountId);
    }
}
