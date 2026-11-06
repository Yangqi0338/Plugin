package com.newzkl.platform.plugin.bi.model.req.goods;

import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 商品销售查询请求
 *
 * <p>只放稳定字段: 主体维度由应用层按当前登录账号注入, 不接受请求传入</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class GoodsSalesReq extends QuerySupport implements Serializable {

    /** 是否按 SKU 粒度返回; 非真值按 SPU 粒度 */
    private Boolean groupBySku;

    /** 返回条数上限
     * @ext 缺省 200, 超过 200 按 200 钳制
     */
    private Integer limit;
}