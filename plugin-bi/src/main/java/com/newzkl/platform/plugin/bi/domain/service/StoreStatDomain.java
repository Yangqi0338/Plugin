package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.res.store.StoreDataflowRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeTrendRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreOnchainSummaryRes;

/**
 * 门店端统计领域服务
 *
 * <p>门店级统计按 store_id 过滤、不按 user_id 过滤(门店行跨供应商), 访问控制由
 * 应用层门店归属校验承担(fail-closed); 宽表行是增量 delta, 查询侧 SUM/COUNT 还原</p>
 */
public interface StoreStatDomain {

    /**
     * 门店经营数据总览(近 30 天 + 紧邻上一个 30 天区间, 供环比)
     *
     * @param storeId 门店ID
     * @return 经营指标
     */
    StoreHomeOverviewRes overview(Long storeId);

    /**
     * 门店近 30 天交易趋势(含今日, 缺失日期补 0)
     *
     * @param storeId 门店ID
     * @return 趋势点列表
     */
    StoreHomeTrendRes trend(Long storeId);

    /**
     * 门店上链统计 (链上证书 tab 统计卡片: 交易节点/可信存证/核验通过率)
     *
     * <p>数据源 bi_dataset_record (上链成功事件落库, 含门店维度): 交易节点按业务事件 ID 去重,
     * 可信存证=6 类数据集数量合计, 核验通过率当前版本默认 100 (数据指标文档口径)</p>
     *
     * @param userId  渠道商账号 (数据隔离)
     * @param storeId 门店ID (可空, 空为该渠道商全部门店汇总)
     * @return 统计出参
     */
    StoreOnchainSummaryRes onchainSummary(Long userId, Long storeId);

    /**
     * 门店经营数据流 (12 项指标近 30 天汇总 + 上一个 30 天区间环比基线 + 轮播最新动态)
     *
     * <p>11 项取门店流量宽表(flow_type 维度, PV/计数类 SUM(count)、UV 类区间内 COUNT(DISTINCT object_id)),
     * 上链 2 项(交易节点/可信存证)取 bi_dataset_record 同口径按两个区间取数; 商品加购链路暂缓出 null;
     * 接入数据域为常量 6</p>
     *
     * @param userId  渠道商账号 (上链 2 项数据隔离)
     * @param storeId 门店ID
     * @return 经营数据流出参
     */
    StoreDataflowRes dataflow(Long userId, Long storeId);
}
