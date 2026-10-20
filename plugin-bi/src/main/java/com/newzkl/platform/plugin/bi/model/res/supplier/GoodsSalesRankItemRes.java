package com.newzkl.platform.plugin.bi.model.res.supplier;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 供应商商品销售排行项
 *
 * <p>一行 = 一个商品(SPU)在两个指标上的累计值; 不返回排名序号(列表顺序即排名, 前端按下标展示)。
 * 宽表只存 {@code spuId}, 商品名称由应用层按 id 批量回查后回填</p>
 */
@Data
public class GoodsSalesRankItemRes implements Serializable {

    /** 商品ID(SPU)
     */
    private Long spuId;

    /** 商品名称
     */
    private String spuName;

    /** 销量(件)
     */
    private Integer salesCount;

    /** 销售额
     * @ext 单位元; 按 spu_id 分组 SUM
     */
    private Money salesAmount;
}