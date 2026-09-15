package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatRealtimeRepository;
import com.newzkl.platform.plugin.bi.domain.service.SupplierStatDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierHomeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierSettleTrendDO;
import com.newzkl.platform.plugin.bi.model.query.SupplierHomeQuery;
import com.newzkl.platform.plugin.bi.model.res.supplier.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SettleTrendItemRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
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

    private final StatRealtimeRepository realtimeRepo;

    /**
     * 供应商 HOME 总览(实时 SUM)
     *
     * <p>宽表行是增量 delta, 必须按当前供应商账号隔离: 不加条件会把所有供应商的增量加成一个数；
     * 账号缺失时返回空结果而非"全体之和", 避免多供应商数据串号</p>
     */
    @Override
    public HomeOverviewRes home(SupplierHomeQuery query) {
        Long supplierId = query.getUserId();
        if (supplierId == null) {
            log.warn("[BI][supplier] HOME 查询缺少供应商账号(userId), 拒绝跨供应商聚合");
            return new HomeOverviewRes();
        }
        query.addSumField("on_shelf_sku_count", "pending_audit_count", "distributed_market_count",
                "covered_channel_count", "month_supply_order_count", "month_settle_amount", "settlement_rate");
        LambdaQueryWrapper<SupplierHomeDO> wrapper = new LambdaQueryWrapper<SupplierHomeDO>()
                .eq(SupplierHomeDO::getUserId, supplierId);
        BizCountMap countMap = realtimeRepo.sum(SupplierHomeDO.class, wrapper, query);
        HomeOverviewRes res = new HomeOverviewRes();
        if (countMap != null) {
            SupplierHomeDO d = CollUtil.getFirst(countMap.camelKeyCountMap().toList(SupplierHomeDO.class));
            TransferUtils.transfer(res, d);
        }
        // TODO: 环比(orderMomRatio)需日表对比, 待日归档后计算
        return res;
    }

    /** 供应商供货结算趋势(按月份) */
    @Override
    public List<SettleTrendItemRes> settleTrend(SupplierHomeQuery query) {
        query.addField("month");
        query.addSumField("amount");
        query.addGroupField("month");
        query.initSortField("month", false);
        BizCountMap countMap = realtimeRepo.sum(SupplierSettleTrendDO.class, new LambdaQueryWrapper<>(), query);
        List<SettleTrendItemRes> list = new ArrayList<>();
        if (countMap != null) {
            List<SupplierSettleTrendDO> rows = countMap.camelKeyCountMap().toList(SupplierSettleTrendDO.class);
            for (SupplierSettleTrendDO row : rows) {
                SettleTrendItemRes item = new SettleTrendItemRes();
                item.setMonth(row.getMonth());
                item.setAmount(row.getAmount());
                list.add(item);
            }
        }
        return list;
    }
}
