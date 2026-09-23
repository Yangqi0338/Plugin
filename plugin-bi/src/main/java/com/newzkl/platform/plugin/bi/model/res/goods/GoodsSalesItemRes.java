package com.newzkl.platform.plugin.bi.model.res.goods;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 商品销售项(三端共用出参)
 *
 * <p>按 SPU 粒度返回时 {@code skuId} 为空; 按 SKU 粒度返回时两者都有。
 * 金额为累计值(查询侧 SUM 还原), 非增量</p>
 */
@Data
public class GoodsSalesItemRes implements Serializable {

    /** 商品(SPU)主键 */
    private Long spuId;

    /** 商品(SKU)主键
     * @ext 按 SPU 粒度查询时为 null
     */
    private Long skuId;

    /** 销量(件) */
    private Integer salesCount;

    /** 货款金额(元)
     * @ext 供货方口径累计成交额
     */
    private Money supplyAmount;

    /** C 端用户付款金额(元)
     * @ext C 端成交额口径累计金额(销售单价 × 件数)
     */
    private Money payAmount;
}