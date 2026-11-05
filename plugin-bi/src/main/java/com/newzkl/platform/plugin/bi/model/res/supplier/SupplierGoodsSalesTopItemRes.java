package com.newzkl.platform.plugin.bi.model.res.supplier;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 商品销量 TOP5 项
 */
@Data
public class SupplierGoodsSalesTopItemRes implements Serializable {

    /**
     * 排名
     *
     * @ext 取值 1~5
     */
    private Integer rank;

    /**
     * 商品 SPU 主键
     */
    private Long spuId;

    /**
     * 商品名称
     */
    private String spuName;

    /**
     * 商品主图
     */
    private String spuImg;

    /**
     * 销量
     */
    private BigDecimal salesQty;

    /**
     * 订单数
     */
    private Integer orderCount;

    /**
     * 销售额
     *
     * @ext 单位分
     */
    private Money salesAmount;

    /**
     * 销量占比
     *
     * @ext 单位 %, 保留 2 位小数
     */
    private BigDecimal ratio;
}
