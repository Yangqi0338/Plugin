package com.newzkl.platform.plugin.bi.model.req.goods;

import lombok.Data;

import java.io.Serializable;

/**
 * 商品销售查询请求
 *
 * <p>只放稳定字段: 主体维度由应用层按当前登录账号注入, 不接受请求传入</p>
 */
@Data
public class GoodsSalesReq implements Serializable {

    /** 排序指标: {@code count} 销量 / {@code payAmount} C 端付款金额 / 其余含空值 = 货款金额 */
    private String sortBy;

    /** 是否按 SKU 粒度返回; 非真值按 SPU 粒度 */
    private Boolean groupBySku;

    /** 返回条数上限
     * @ext 缺省 200, 超过 200 按 200 钳制
     */
    private Integer limit;
}