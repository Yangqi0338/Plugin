package com.newzkl.platform.plugin.bi.application.service;

import com.newzkl.platform.plugin.bi.model.req.admin.MmtHomePeriodReq;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtGoodsRankRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeMonthTrendRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeTodoRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtStoreRankRes;

import java.util.List;

/**
 * MMT 小中台首页查询服务
 */
public interface MmtHomeService {

    /**
     * 经营数据
     *
     * @param req 周期请求
     * @return 八项经营指标及环比
     */
    MmtHomeOverviewRes overview(MmtHomePeriodReq req);

    /**
     * 月度渠道商结算金额与销售订单趋势
     *
     * @return 本月及上月同期趋势
     */
    MmtHomeMonthTrendRes monthTrend();

    /**
     * 商品销量 TOP5
     *
     * @param req 周期请求
     * @return 商品排行
     */
    List<MmtGoodsRankRes> goodsTop5(MmtHomePeriodReq req);

    /**
     * 店铺营业额 TOP5
     *
     * @param req 周期请求
     * @return 店铺排行
     */
    List<MmtStoreRankRes> storeTop5(MmtHomePeriodReq req);

    /**
     * 待办事项汇总
     *
     * @return 六项待办数量
     */
    MmtHomeTodoRes todo();
}
