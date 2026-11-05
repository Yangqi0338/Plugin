package com.newzkl.platform.plugin.bi.application.service.impl;

import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.plugin.bi.action.config.BiProperties;
import com.newzkl.platform.plugin.bi.application.service.SupplierWorkbenchService;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierCurrentValueApi;
import com.newzkl.platform.plugin.bi.domain.service.SupplierWorkbenchStatDomain;
import com.newzkl.platform.plugin.bi.model.dto.SupplierTodoCountInfo;
import com.newzkl.platform.plugin.bi.model.enums.SupplierGoodsSalesTopPeriod;
import com.newzkl.platform.plugin.bi.model.enums.SupplierOverviewPeriod;
import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierDailySalesReq;
import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierGoodsSalesTopReq;
import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierOverviewReq;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierDailySalesRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierGoodsSalesTopItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchCurrentRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchTodoRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchTrendRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/** 供应商工作台应用服务实现: 账号注入 + 缓存 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierWorkbenchServiceImpl implements SupplierWorkbenchService {

    private final SupplierWorkbenchStatDomain workbenchStatDomain;

    private final SupplierCurrentValueApi currentValueApi;

    @Override
    public SupplierWorkbenchOverviewRes overview(SupplierOverviewReq req) {
        SupplierOverviewPeriod period = req == null || req.getPeriod() == null
                ? SupplierOverviewPeriod.TODAY : req.getPeriod();
        SupplierWorkbenchOverviewRes res = new SupplierWorkbenchOverviewRes();
        res.setPeriod(period);
        Long accountId = SecurityUtils.getAccountId();
        if (accountId == null) {
            log.warn("[BI][supplier] 工作台总览缺少登录账号, fail-closed");
            return res;
        }
        String key = "bi:supplier:workbench:overview:" + accountId + ":" + period.name();
        return BiCache.getOrSet(key, BiProperties.supplierCacheTtl,
                () -> workbenchStatDomain.overview(accountId, period));
    }

    @Override
    public SupplierWorkbenchCurrentRes currentMetrics() {
        Long accountId = SecurityUtils.getAccountId();
        if (accountId == null) {
            log.warn("[BI][supplier] 工作台当前值缺少登录账号, fail-closed");
            return new SupplierWorkbenchCurrentRes();
        }
        return BiCache.getOrSet("bi:supplier:workbench:current:" + accountId,
                BiProperties.supplierCacheTtl, () -> workbenchStatDomain.currentMetrics(accountId));
    }

    @Override
    public SupplierWorkbenchTrendRes trend() {
        Long accountId = SecurityUtils.getAccountId();
        if (accountId == null) {
            log.warn("[BI][supplier] 工作台趋势缺少登录账号, fail-closed");
            return new SupplierWorkbenchTrendRes();
        }
        return BiCache.getOrSet("bi:supplier:workbench:trend:" + accountId,
                BiProperties.supplierCacheTtl, () -> workbenchStatDomain.trend(accountId));
    }

    @Override
    public List<SupplierGoodsSalesTopItemRes> goodsSalesTop(SupplierGoodsSalesTopReq req) {
        Long accountId = SecurityUtils.getAccountId();
        if (accountId == null) {
            log.warn("[BI][supplier] TOP5 缺少登录账号, fail-closed");
            return new ArrayList<>();
        }
        SupplierGoodsSalesTopPeriod period = req == null || req.getPeriod() == null
                ? SupplierGoodsSalesTopPeriod.LAST_7_DAYS : req.getPeriod();
        int days = period.getDays();
        String key = "bi:supplier:workbench:top:" + accountId + ":" + days;
        return BiCache.getOrSet(key, BiProperties.supplierCacheTtl,
                () -> workbenchStatDomain.goodsSalesTop(accountId, days));
    }

    @Override
    public SupplierDailySalesRes dailySales(SupplierDailySalesReq req) {
        Long accountId = SecurityUtils.getAccountId();
        if (accountId == null) {
            log.warn("[BI][supplier] 每日销售数据缺少登录账号, fail-closed");
            return new SupplierDailySalesRes();
        }
        int days = req == null || req.getDays() == null ? 7 : req.getDays();
        int pageNo = req == null || req.getPageNo() == null ? 1 : req.getPageNo();
        int pageSize = req == null || req.getPageSize() == null ? 10 : req.getPageSize();
        String key = "bi:supplier:workbench:daily:" + accountId + ":" + days + ":" + pageNo + ":" + pageSize;
        return BiCache.getOrSet(key, BiProperties.supplierCacheTtl,
                () -> workbenchStatDomain.dailySales(accountId, days, pageNo, pageSize));
    }

    @Override
    public SupplierWorkbenchTodoRes todo() {
        Long accountId = SecurityUtils.getAccountId();
        if (accountId == null) {
            log.warn("[BI][supplier] 工作台待办缺少登录账号, fail-closed");
            return new SupplierWorkbenchTodoRes();
        }
        return BiCache.getOrSet("bi:supplier:workbench:todo:" + accountId,
                BiProperties.todoCacheTtl, () -> assembleTodo(currentValueApi.todo(accountId)));
    }

    private SupplierWorkbenchTodoRes assembleTodo(SupplierTodoCountInfo info) {
        SupplierWorkbenchTodoRes res = new SupplierWorkbenchTodoRes();
        res.getMerchant().setOperationTodoCount(info.getOperationTodoCount());
        res.getMerchant().setPendingViolationCount(info.getPendingViolationCount());
        res.getOrder().setWaitDeliveryCount(info.getWaitDeliveryCount());
        res.getOrder().setNearTimeoutCount(info.getNearTimeoutCount());
        res.getAfterSale().setPendingAfterSaleCount(info.getPendingAfterSaleCount());
        res.getGoods().setLowStockCount(info.getLowStockCount());
        res.getGoods().setSoldOutCount(info.getSoldOutCount());
        return res;
    }
}
