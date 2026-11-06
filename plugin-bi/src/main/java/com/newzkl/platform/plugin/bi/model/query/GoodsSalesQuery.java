package com.newzkl.platform.plugin.bi.model.query;

import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.model.req.goods.GoodsSalesReq;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.Map;

/**
 * 商品销售(通用宽表)查询
 *
 * <p>维度过滤与字段/排序声明都走本对象: 维度值由应用层按端注入(供应商账号/渠道商账号), 不由请求传入</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class GoodsSalesQuery extends QuerySupport {

    /** 维度列过滤(如供应商账号 / 渠道商账号 / 商品主键); 值可为单值(等值)或集合(集合内命中),
     * 为空表示全表口径(平台侧)
     */
    private Map<String, Object> dimFilters;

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
            query.reset(req);
            query.setGroupBySku(req.getGroupBySku());
            query.setLimit(req.getLimit());
        }
        return query;
    }

    /**
     * 商品销售排序方案
     *
     * <p>指标是分组聚合后的结果别名, 只能按别名排序, 不能落到单表列</p>
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 默认排序, 货款金额倒序
         */
        DEFAULT(-1, "supply_amount", "DESC"),
        /**
         * 销量
         */
        SALES_COUNT(1, "sales_count", "DESC"),
        /**
         * C 端付款金额
         */
        PAY_AMOUNT(2, "pay_amount", "DESC");

        /**
         * 排序编码
         */
        private final Integer code;

        /**
         * 排序字段, 多字段逗号分隔
         */
        private final String field;

        /**
         * 排序方向, 多字段逗号分隔
         */
        private final String mode;
    }
}