package com.newzkl.platform.plugin.bi.model.query;

import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.model.req.goods.GoodsSalesReq;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Map;

/**
 * 商品销售(通用宽表)查询
 *
 * <p>维度过滤与字段/排序声明都走本对象: 维度值由应用层按端注入(供应商账号/渠道商账号), 不由请求传入</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class GoodsSalesQuery extends QuerySupport {

    /** 维度列过滤(如 {@code supplier_id} / {@code channel_id} / {@code spu_id}); 值可为单值(等值)或集合(集合内命中),
     * 为空表示全表口径(平台侧)
     */
    private Map<String, Object> dimFilters;

    /** 排序指标: {@code count} 销量 / {@code payAmount} C 端付款金额 / 其余含空值 = 货款金额 */
    private String sortBy;

    /** 是否按 SKU 粒度分组; 非真值按 SPU 粒度(SPU 销量 = 其 SKU 行聚合) */
    private Boolean groupBySku;

    /**
     * 由请求体装配查询(供各端应用层复用)
     *
     * <p>维度过滤由调用方(应用层)按当前登录账号注入, 请求体只提供排序/粒度/条数</p>
     *
     * @param req        查询请求, 可为 null(全部走缺省)
     * @param dimFilters 维度列过滤, null 表示全表口径
     */
    public static GoodsSalesQuery of(GoodsSalesReq req, Map<String, Object> dimFilters) {
        GoodsSalesQuery query = new GoodsSalesQuery();
        query.setDimFilters(dimFilters);
        if (req != null) {
            query.setSortBy(req.getSortBy());
            query.setGroupBySku(req.getGroupBySku());
            query.setLimit(req.getLimit());
        }
        return query;
    }
}