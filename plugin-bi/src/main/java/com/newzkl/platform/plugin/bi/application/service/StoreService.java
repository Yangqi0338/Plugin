package com.newzkl.platform.plugin.bi.application.service;

import com.newzkl.platform.plugin.bi.model.dto.StoreBrief;
import com.newzkl.platform.plugin.bi.model.req.store.StoreHomeReq;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDataflowRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeTrendRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreOnchainSummaryRes;

/**
 * 门店端 BI 应用编排服务
 *
 * <p>负责登录主体(channel)到门店上下文的解析(fail-closed)、缓存与领域编排</p>
 */
public interface StoreService {

    /**
     * 门店上下文解析(fail-closed)
     *
     * <p>HTTP 查询与 SSE 订阅共用的同一解析权威: 账号缺失/名下无门店/多店未传 storeId/
     * storeId 非名下门店均返回 null; 单店账号未传 storeId 默认直取唯一门店</p>
     *
     * @param accountId 渠道商账号ID
     * @param storeId   门店ID, 可空
     * @return 解析成功的门店概要, 解析失败返回 null
     */
    StoreBrief resolveStore(Long accountId, Long storeId);

    /**
     * 门店经营数据总览
     *
     * @param req 门店参数
     * @return 经营指标, 门店上下文解析失败时返回空壳
     */
    StoreHomeOverviewRes homeOverview(StoreHomeReq req);

    /**
     * 门店近 30 天交易趋势
     *
     * @param req 门店参数
     * @return 趋势点列表, 门店上下文解析失败时返回空壳
     */
    StoreHomeTrendRes homeTrend(StoreHomeReq req);

    /**
     * 门店级上链数据总览
     *
     * @param req 门店参数
     * @return 上链数据(B3 未就绪字段 null), 门店上下文解析失败时返回空壳
     */
    StoreOnchainSummaryRes onchainSummary(StoreHomeReq req);

    /**
     * 门店经营数据流 (12 项指标近 30 天汇总 + 上一个 30 天环比基线 + 轮播最新动态)
     *
     * @param req 门店参数
     * @return 经营数据流出参, 门店上下文解析失败时返回空壳
     */
    StoreDataflowRes dataflow(StoreHomeReq req);
}
