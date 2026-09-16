package com.newzkl.platform.plugin.bi.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.plugin.bi.application.service.SupplierService;
import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierGoodsSalesRankReq;
import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierSettleTrendReq;
import com.newzkl.platform.plugin.bi.model.res.supplier.GoodsSalesRankItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SettleTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.TodoOverviewRes;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 供应商BI控制器
 */
@RestController("biSupplierController")
@RequestMapping("/bi/supplier")
@RequiredArgsConstructor
public class SupplierController {

    private final SupplierService biAppService;

    /** 供应商 HOME 总览 */
    @PostMapping("/home")
    public PlatformResult<HomeOverviewRes> home() {
        return PlatformResult.success(biAppService.supplierHome());
    }

    /** 供应商待办总览(等待发货/售后单/库存紧张/商品售罄/待审核工单) */
    @PostMapping("/todo")
    public PlatformResult<TodoOverviewRes> todo() {
        return PlatformResult.success(biAppService.supplierTodo());
    }

    /** 供应商商品销售排行(前 10); 请求体可空, sortBy=count 按销量, 缺省按销售额 */
    @PostMapping("/goodsSalesTop")
    public PlatformResult<List<GoodsSalesRankItemRes>> goodsSalesTop(
            @RequestBody(required = false) SupplierGoodsSalesRankReq req) {
        return PlatformResult.success(biAppService.supplierGoodsSalesRank(req));
    }

    /** 供应商供货结算趋势(万元); 请求体可空, 区间缺省近 12 个自然月 */
    @PostMapping("/settleTrend")
    public PlatformResult<List<SettleTrendItemRes>> settleTrend(@RequestBody(required = false) SupplierSettleTrendReq req) {
        return PlatformResult.success(biAppService.supplierSettleTrend(req));
    }
}
