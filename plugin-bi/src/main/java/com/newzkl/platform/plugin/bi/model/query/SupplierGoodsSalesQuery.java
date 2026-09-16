package com.newzkl.platform.plugin.bi.model.query;

import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 供应商商品销售排行查询
 *
 * <p>主体隔离维度与字段/排序声明都走本对象: 应用层注入 {@code userId}(当前登录供应商账号),
 * domain 侧按 {@code sortBy} 决定排序指标(销售额/销量)并声明 SQL 分组与排序</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class SupplierGoodsSalesQuery extends QuerySupport {

    /** 供应商账号ID(数据隔离维度, 由应用层用当前登录账号注入) */
    private Long userId;

    /** 排序指标: {@code amount} 销售额(默认) / {@code count} 销量; 空或非法值按销售额处理 */
    private String sortBy;
}
