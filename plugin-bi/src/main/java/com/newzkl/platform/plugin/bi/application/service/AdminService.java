package com.newzkl.platform.plugin.bi.application.service;

import com.newzkl.platform.plugin.bi.model.req.goods.GoodsSalesReq;
import com.newzkl.platform.plugin.bi.model.res.admin.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.HomeTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MonthSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.goods.GoodsSalesItemRes;

import java.util.List;

/**
 * 平台 BI 应用编排服务
 *
 * <p>平台仅保留首页三接口的编排入口: 实时概况 / 近7日趋势 / 本月累计。</p>
 */
public interface AdminService {

    /** 今日(实时表) + 昨日(日表) 实时概况 */
    HomeOverviewRes homeOverview();

    /** 近7日 GMV + 上链量趋势 */
    List<HomeTrendItemRes> homeTrend();

    /** 本月累计: GMV/订单数/退款/新增会员/新入驻 */
    MonthSummaryRes monthSummary();

    /**
     * 平台每个商品(SPU)的总销量/金额(全局口径)
     *
     * @param req 排序/粒度/条数请求(可空)
     * @return 商品销售项列表(不按主体过滤)
     */
    List<GoodsSalesItemRes> goodsSales(GoodsSalesReq req);
}