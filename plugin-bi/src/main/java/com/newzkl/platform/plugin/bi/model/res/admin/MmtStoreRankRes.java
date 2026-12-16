package com.newzkl.platform.plugin.bi.model.res.admin;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * MMT 店铺营业额排行项
 */
@Data
public class MmtStoreRankRes implements Serializable {

    /** 排名 */
    private Integer rank;

    /** 门店主键 */
    private Long storeId;

    /** 门店编号 */
    private String storeCode;

    /** 门店名称 */
    private String name;

    /** 门店 logo */
    private String logo;

    /** 是否自营 */
    private Boolean selfOperated;

    /** 当前在售 SPU 数 */
    private Integer listedGoodsCount;

    /** 当前有效门店会员账号数 */
    private Integer memberCount;

    /** 销量 */
    private Integer salesCount;

    /** 订单数 */
    private Integer orderCount;

    /** 成交额 */
    private Money salesAmount = Money.ZERO;
}
