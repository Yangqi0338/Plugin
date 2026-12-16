package com.newzkl.platform.plugin.bi.model.res.admin;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * MMT 商品销量排行项
 */
@Data
public class MmtGoodsRankRes implements Serializable {

    /** 排名 */
    private Integer rank;

    /** 商品 SPU 主键 */
    private Long spuId;

    /** 商品名称 */
    private String name;

    /** 商品图片 */
    private String image;

    /** 销量 */
    private Integer salesCount;

    /** 订单数 */
    private Integer orderCount;

    /** 成交额 */
    private Money salesAmount = Money.ZERO;

    /** 销量占比(%) */
    private BigDecimal sharePercent;
}
