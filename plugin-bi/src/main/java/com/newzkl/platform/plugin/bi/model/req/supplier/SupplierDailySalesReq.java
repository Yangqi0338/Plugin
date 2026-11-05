package com.newzkl.platform.plugin.bi.model.req.supplier;

import lombok.Data;

import java.io.Serializable;

/**
 * 每日销售数据请求
 */
@Data
public class SupplierDailySalesReq implements Serializable {

    /**
     * 天数
     *
     * @ext 取值 7 或 30, 缺省 7
     */
    private Integer days;

    /**
     * 页码
     *
     * @ext 从 1 开始
     */
    private Integer pageNo;

    /**
     * 每页条数
     *
     * @ext 取值 1~100, 缺省 10
     */
    private Integer pageSize;
}
