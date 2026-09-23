package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.base.common.ddd.facade.GoodsSalesSummary;
import com.newzkl.platform.plugin.bi.model.query.GoodsSalesQuery;
import com.newzkl.platform.plugin.bi.model.res.goods.GoodsSalesItemRes;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 商品销售(通用宽表)统计领域服务
 *
 * <p>三端共用一个实现: 平台按 SPU 全局聚合, 供应商/渠道商在 {@code query.dimFilters} 上带各自的归属列
 * 过滤。范围取全部历史(实时表 + 全量日表), 维度过滤缺失时不退化为全表口径</p>
 */
public interface GoodsSalesStatDomain {

    /**
     * 商品销量/金额按商品分组聚合
     *
     * @param query 维度过滤 + 分组粒度 + 排序指标 + 条数上限
     * @return 商品销售项(按排序指标倒序, 已按上限截断); 无数据返回空集合, 永不为 null
     */
    List<GoodsSalesItemRes> goodsSales(GoodsSalesQuery query);

    /**
     * 一批市场的销量与销售额汇总(按市场分组)
     *
     * <p>商品归属多个市场时在每个市场各计一份(跨市场重复计), 故各市场汇总之和不等于商品口径总和</p>
     *
     * @param marketIds 市场主键集合; 为空表示无命中, 返回空 Map(不退化成全表口径)
     * @return 市场主键 → 销量与销售额汇总; 无成交的市场不落键, 永不为 null
     */
    Map<Long, GoodsSalesSummary> marketGoodsSales(Collection<Long> marketIds);
}