package com.newzkl.platform.plugin.bi.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.application.service.SupplierBlockchainStatService;
import com.newzkl.platform.plugin.bi.application.service.SupplierVideoMaterialService;
import com.newzkl.platform.plugin.bi.application.service.SupplierWorkbenchService;
import com.newzkl.platform.plugin.bi.application.service.SupplierMarketOverviewService;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierMarketOverviewRes;
import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierDailySalesReq;
import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierGoodsSalesTopReq;
import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierOverviewReq;
import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierVideoMaterialOverviewReq;
import com.newzkl.platform.plugin.bi.model.query.SupplierVideoMaterialQuery;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierVideoMaterialItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierVideoMaterialOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierDailySalesRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierEvidenceDataStatRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierEvidenceOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierGoodsSalesTopItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchCurrentRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchTodoRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchTrendRes;
import jakarta.validation.Valid;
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
@RoleLimit(client = {AccountEnum.Client.SUPPLIER})
public class SupplierController {

    private final SupplierWorkbenchService supplierWorkbenchService;

    private final SupplierBlockchainStatService supplierBlockchainStatService;

    private final SupplierVideoMaterialService supplierVideoMaterialService;

    private final SupplierMarketOverviewService supplierMarketOverviewService;

    /**
     * 查询当前供应商绑定市场的商品总览
     *
     * @return 市场名称和商品选品指标
     */
    @PostMapping("/marketGoods/overview")
    public PlatformResult<SupplierMarketOverviewRes> marketGoodsOverview() {
        return PlatformResult.success(supplierMarketOverviewService.overview());
    }

    /**
     * 供应商工作台经营总览
     *
     * @param req 统计周期, 缺省今日
     * @return 本周期/上周期经营指标与流量指标
     */
    @PostMapping("/workbench/overview")
    public PlatformResult<SupplierWorkbenchOverviewRes> workbenchOverview(
            @RequestBody(required = false) SupplierOverviewReq req) {
        return PlatformResult.success(supplierWorkbenchService.overview(req));
    }

    /**
     * 供应商工作台当前值
     *
     * @return 在架 SKU、待审核 SKU、已分发市场、覆盖渠道、保证金、商品席位
     */
    @PostMapping("/workbench/current")
    public PlatformResult<SupplierWorkbenchCurrentRes> workbenchCurrent() {
        return PlatformResult.success(supplierWorkbenchService.currentMetrics());
    }

    /**
     * 供应商工作台本月趋势
     *
     * @return 本月/上月同期结算金额与供货订单序列
     */
    @PostMapping("/workbench/trend")
    public PlatformResult<SupplierWorkbenchTrendRes> workbenchTrend() {
        return PlatformResult.success(supplierWorkbenchService.trend());
    }

    /**
     * 供应商工作台商品销量 TOP5
     *
     * @param req 统计周期
     * @return TOP5 商品销量与占比
     */
    @PostMapping("/workbench/goodsSalesTop")
    public PlatformResult<List<SupplierGoodsSalesTopItemRes>> workbenchGoodsSalesTop(
            @RequestBody(required = false) SupplierGoodsSalesTopReq req) {
        return PlatformResult.success(supplierWorkbenchService.goodsSalesTop(req));
    }

    /**
     * 供应商工作台每日销售数据
     *
     * @param req 天数与分页
     * @return 每日销售数据分页
     */
    @PostMapping("/workbench/dailySales")
    public PlatformResult<SupplierDailySalesRes> workbenchDailySales(
            @RequestBody(required = false) SupplierDailySalesReq req) {
        return PlatformResult.success(supplierWorkbenchService.dailySales(req));
    }

    /**
     * 供应商工作台分组待办
     *
     * @return 商家/订单/售后/商品四组当前值
     */
    @PostMapping("/workbench/todo")
    public PlatformResult<SupplierWorkbenchTodoRes> workbenchTodo() {
        return PlatformResult.success(supplierWorkbenchService.todo());
    }

    // ==================== 存证链 ====================

    /**
     * 供应商存证链总览统计
     *
     * @return 累计存证/今日/昨日/已签发证书/累计核验查询
     */
    @PostMapping("/blockchain/overview")
    public PlatformResult<SupplierEvidenceOverviewRes> blockchainOverview() {
        return PlatformResult.success(supplierBlockchainStatService.overview());
    }

    /**
     * 供应商存证数据统计
     *
     * @return 类型分布(累计) + 近 30 天趋势
     */
    @PostMapping("/blockchain/evidence/statistics")
    public PlatformResult<SupplierEvidenceDataStatRes> blockchainEvidenceStatistics() {
        return PlatformResult.success(supplierBlockchainStatService.evidenceStatistics());
    }

    /**
     * 供应商视频素材经营总览
     *
     * @param req 近 7 天或近 30 天
     * @return 素材数量、关联引用、归因金额与曝光统计
     */
    @PostMapping("/videoMaterial/overview")
    public PlatformResult<SupplierVideoMaterialOverviewRes> videoMaterialOverview(
            @Valid @RequestBody(required = false) SupplierVideoMaterialOverviewReq req) {
        return PlatformResult.success(supplierVideoMaterialService.overview(req));
    }

    /**
     * 供应商视频素材业务分页及累计统计
     *
     * @param req 原素材业务分页条件
     * @return 保持原分页顺序并叠加素材统计的记录
     */
    @PostMapping("/videoMaterial/page")
    public PlatformResult<Page<SupplierVideoMaterialItemRes>> videoMaterialPage(@Valid @RequestBody SupplierVideoMaterialQuery req) {
        return PlatformResult.success(supplierVideoMaterialService.page(SecurityUtils.getAccountId(), req));
    }
}
