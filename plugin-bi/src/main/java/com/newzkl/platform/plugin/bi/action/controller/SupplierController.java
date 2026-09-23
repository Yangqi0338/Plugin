package com.newzkl.platform.plugin.bi.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.plugin.bi.application.service.SupplierService;
import com.newzkl.platform.plugin.bi.model.req.goods.GoodsSalesReq;
import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierGoodsSalesRankReq;
import com.newzkl.platform.plugin.bi.model.res.goods.GoodsSalesItemRes;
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

    /**
     * 供应商 HOME 总览
     *
     * @return 供应商首页总览数据
     */
    @PostMapping("/home")
    public PlatformResult<HomeOverviewRes> home() {
        return PlatformResult.success(biAppService.supplierHome());
    }

    /**
     * 供应商待办总览
     *
     * @return 供应商待办数据(等待发货/售后单/库存紧张/商品售罄/待审核工单)
     */
    @PostMapping("/todo")
    public PlatformResult<TodoOverviewRes> todo() {
        return PlatformResult.success(biAppService.supplierTodo());
    }

    /**
     * 供应商商品销售排行(前 10)
     *
     * @param req 排序请求(可空), sortBy=count 按销量, 缺省按销售额
     * @return 商品销售排行项列表
     */
    @PostMapping("/goodsSalesTop")
    public PlatformResult<List<GoodsSalesRankItemRes>> goodsSalesTop(
            @RequestBody(required = false) SupplierGoodsSalesRankReq req) {
        return PlatformResult.success(biAppService.supplierGoodsSalesRank(req));
    }

    /**
     * 供应商供货结算趋势
     *
     * @return 逐月结算趋势项列表
     */
    @PostMapping("/settleTrend")
    public PlatformResult<List<SettleTrendItemRes>> settleTrend() {
        return PlatformResult.success(biAppService.supplierSettleTrend());
    }

    /**
     * 供应商每个商品(SPU)的总销量/金额
     *
     * @param req 排序/粒度/条数请求(可空), sortBy=count 按销量, payAmount 按 C 端付款金额, 缺省按货款金额
     * @return 商品销售项列表(按当前登录供应商隔离)
     */
    @PostMapping("/goodsSales")
    public PlatformResult<List<GoodsSalesItemRes>> goodsSales(@RequestBody(required = false) GoodsSalesReq req) {
        return PlatformResult.success(biAppService.supplierGoodsSales(req));
    }
}
