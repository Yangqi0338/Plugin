package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.SupplierStatDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierGoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierHomeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierSettleTrendDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierTodoDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import com.newzkl.platform.plugin.bi.model.query.SupplierGoodsSalesQuery;
import com.newzkl.platform.plugin.bi.model.query.SupplierHomeQuery;
import com.newzkl.platform.plugin.bi.model.res.supplier.GoodsSalesRankItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SettleTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.TodoOverviewRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 供应商侧(supplier)统计领域服务
 *
 * <p>按 client 维度划分: 本类只负责 {@code supplier} 端宽表的维度查询。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierStatDomainImpl implements SupplierStatDomain {

    /** 商品销售排行取前 N 条(本期固定 10, 不接受前端传入) */
    private static final int SALES_RANK_TOP_N = 10;

    /** 排序指标: 销量 */
    private static final String SORT_BY_COUNT = "count";

    private final BiStatSumDomain statSumDomain;

    /**
     * 供应商 HOME 总览
     *
     * <p>宽表行是增量 delta, 必须按当前供应商账号隔离: 不加条件会把所有供应商的增量加成一个数；
     * 账号缺失时返回空结果而非"全体之和", 避免多供应商数据串号</p>
     *
     * <p>按时间范围取数(见 {@link BiStatRange}): 实时宽表只保留当天、历史行在日宽表 ——
     * 当前值类字段取 {@code TOTAL}(实时 + 全量日表), 本月类字段取 {@code MONTH}(实时 + 本月日表)</p>
     */
    @Override
    public HomeOverviewRes home(SupplierHomeQuery query) {
        Long supplierId = query.getUserId();
        if (supplierId == null) {
            log.warn("[BI][supplier] HOME 查询缺少供应商账号(userId), 拒绝跨供应商聚合");
            return new HomeOverviewRes();
        }
        HomeOverviewRes res = new HomeOverviewRes();

        // 当前值类: 实时(今天) + 全量日表
        SupplierHomeQuery totalQuery = new SupplierHomeQuery();
        totalQuery.addSumField("on_shelf_sku_count", "pending_audit_count", "distributed_market_count",
                "covered_channel_count", "settlement_rate");
        BizCountMap totalMap = statSumDomain.sum(SupplierHomeDO.class, supplierId, BiStatRange.TOTAL, totalQuery);
        if (totalMap != null) {
            SupplierHomeDO total = CollUtil.getFirst(totalMap.camelKeyCountMap().toList(SupplierHomeDO.class));
            if (total != null) {
                TransferUtils.transfer(res, total);
            }
        }

        // 本月类: 实时(今天) + 本月日表
        SupplierHomeQuery monthQuery = new SupplierHomeQuery();
        monthQuery.addSumField("month_supply_order_count", "month_settle_amount");
        BizCountMap monthMap = statSumDomain.sum(SupplierHomeDO.class, supplierId, BiStatRange.MONTH, monthQuery);
        if (monthMap != null) {
            SupplierHomeDO month = CollUtil.getFirst(monthMap.camelKeyCountMap().toList(SupplierHomeDO.class));
            if (month != null) {
                res.setMonthSupplyOrderCount(month.getMonthSupplyOrderCount());
                res.setMonthSettleAmount(Money.of(month.getMonthSettleAmount()));
            }
        }

        return res;
    }

    /**
     * 供应商待办总览(5 项当前存量)
     *
     * <p>5 个字段都是"当前值"类(状态补偿增量的 SUM): 实时宽表只留当天、历史行在日表 → 取
     * {@link BiStatRange#TOTAL}(实时 + 全量日表); 与 {@link #home} 同样按当前供应商账号隔离,
     * 账号缺失 fail-closed 返回空对象而非全体之和</p>
     */
    @Override
    public TodoOverviewRes todo(SupplierHomeQuery query) {
        Long supplierId = query.getUserId();
        if (supplierId == null) {
            log.warn("[BI][supplier] TODO 查询缺少供应商账号(userId), 拒绝跨供应商聚合");
            return new TodoOverviewRes();
        }
        TodoOverviewRes res = new TodoOverviewRes();

        // 当前值类: 实时(今天) + 全量日表
        SupplierHomeQuery todoQuery = new SupplierHomeQuery();
        todoQuery.addSumField("wait_delivery_count", "after_sale_count", "stock_warn_count",
                "sold_out_count", "pending_work_order_count");
        BizCountMap countMap = statSumDomain.sum(SupplierTodoDO.class, supplierId, BiStatRange.TOTAL, todoQuery);
        if (countMap != null) {
            SupplierTodoDO todo = CollUtil.getFirst(countMap.camelKeyCountMap().toList(SupplierTodoDO.class));
            if (todo != null) {
                TransferUtils.transfer(res, todo);
            }
        }
        return res;
    }

    /**
     * 供应商供货结算趋势(按月份)
     *
     * <p>宽表列按万元存, 出参归一为元。只统计 {@code query.startTime ~ endTime}(闭区间整天)内的结算行,
     * 且按当前供应商账号隔离: 区间内的历史月落在日表、今天落在实时表 → 走统一范围聚合的显式区间重载。
     * 两份来源合并后顺序不再可靠, 故按月份键重排({@code yyyy-MM} 的字符串序即时间序)</p>
     */
    @Override
    public List<SettleTrendItemRes> settleTrend(SupplierHomeQuery query) {
        Long supplierId = query.getUserId();
        if (supplierId == null) {
            log.warn("[BI][supplier] 结算趋势查询缺少供应商账号(userId), 拒绝跨供应商聚合");
            return new ArrayList<>();
        }
        query.addField("month");
        query.addSumField("amount");
        query.addGroupField("month");
        BizCountMap countMap = statSumDomain.sum(SupplierSettleTrendDO.class, supplierId,
                DateTime.of(query.getStartTime()), query.getEndTime(), query);
        List<SettleTrendItemRes> list = new ArrayList<>();
        if (countMap == null) {
            return list;
        }
        for (SupplierSettleTrendDO row : countMap.camelKeyCountMap().toList(SupplierSettleTrendDO.class)) {
            SettleTrendItemRes item = new SettleTrendItemRes();
            item.setMonth(row.getMonth());
            // 宽表按万元存(写侧由分换算), 出参归一为元
            BigDecimal wanAmount = row.getAmount();
            item.setAmount(Money.of(wanAmount == null ? null
                    : wanAmount.multiply(BigDecimal.valueOf(10000))));
            list.add(item);
        }
        list.sort(Comparator.comparing(SettleTrendItemRes::getMonth,
                Comparator.nullsLast(Comparator.naturalOrder())));
        return list;
    }

    /**
     * 供应商商品销售排行(按销售额或销量取前 10)
     *
     * <p>口径: 按 {@code spu_id} 分组, SUM 销售额/销量; 排序指标由 {@code query.sortBy} 决定
     * ({@code count}=销量, 其余含空值=销售额)。范围取 {@link BiStatRange#TOTAL}(实时 + 全量日表 = 全部历史),
     * 并按当前供应商账号隔离</p>
     *
     * <p>取数走**跨表合并聚合**（实时表与日表 UNION ALL 后在合并集合上 ORDER BY + LIMIT）：TOP-N 与排序
     * 都在 SQL 侧完成 —— 单表分别 LIMIT 无法保证全局 TOP-N，两条 SQL 还是两个快照（与归档重叠时会重复/漏计）。
     * 行顺序即 SQL 的顺序，故此处不再内存重排</p>
     */
    @Override
    public List<GoodsSalesRankItemRes> goodsSalesRank(SupplierGoodsSalesQuery query) {
        Long supplierId = query.getUserId();
        if (supplierId == null) {
            log.warn("[BI][supplier] 商品销售排行查询缺少供应商账号(userId), 拒绝跨供应商聚合");
            return new ArrayList<>();
        }
        boolean byCount = SORT_BY_COUNT.equalsIgnoreCase(StrUtil.trim(query.getSortBy()));
        query.addField("spu_id");
        query.addSumField("sales_amount", "sales_count");
        query.addGroupField("spu_id");
        query.initSortField(byCount ? "sales_count" : "sales_amount", true);
        query.setLimit(SALES_RANK_TOP_N);

        BizCountMap countMap = statSumDomain.sumAcrossTables(SupplierGoodsSalesDO.class, supplierId,
                BiStatRange.TOTAL, query);
        List<GoodsSalesRankItemRes> list = new ArrayList<>();
        if (countMap == null) {
            return list;
        }
        for (SupplierGoodsSalesDO row : countMap.camelKeyCountMap().toList(SupplierGoodsSalesDO.class)) {
            if (row.getSpuId() == null) {
                continue;
            }
            GoodsSalesRankItemRes item = new GoodsSalesRankItemRes();
            item.setSpuId(row.getSpuId());
            item.setSalesCount(row.getSalesCount());
            item.setSalesAmount(Money.of(row.getSalesAmount()));
            list.add(item);
        }
        return list;
    }
}
