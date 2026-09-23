package com.newzkl.platform.plugin.bi.model.req.supplier;

import lombok.Data;

/**
 * 供应商商品销售排行查询请求
 *
 * <p>排名条数本期固定为前 10(由后端常量控制, 不接受前端传入); 只暴露排序指标。
 * 主体隔离仍由应用层注入当前登录供应商账号, 不接受请求传入</p>
 */
@Data
public class SupplierGoodsSalesRankReq {

    /** 排序指标: {@code amount} 销售额(空/缺省/非法值均按此) / {@code count} 销量
     */
    private String sortBy;
}