package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 市场商品销售宽表(市场 × 商品)
 *
 * <p>一行 = 一笔成交的一个 SKU 行在**某一个市场**上的增量: 商品归属于哪些市场就按市场各记一份,
 * 跨市场重复计(口径要求), 商品移出市场后已累计的历史值保留。查询侧按市场分组 SUM 还原市场销量/销售额</p>
 *
 * <p>本表为平台全局事实, 不按账号主体分表, 故 {@code userId} 恒空; 金额单位为元(写入侧由分换算 movePointLeft(2))</p>
 *
 * <p>表名(由 {@code @BITableName} + 实体名生成): 实时表 {@code dws_realtime_admin_market_goods_sales} |
 * 日表 {@code dws_day_admin_market_goods_sales}; 两张表由 {@code BiTableAutoDdl} 启动时自动建,
 * 并已在 {@code DwsDayArchiveTask.WIDE_TABLES} 登记归档</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.ADMIN)
public class MarketGoodsSalesDO extends BIBaseDO {

    /** 市场主键 */
    private Long marketId;

    /** 商品(SPU)主键 */
    private Long spuId;

    /** 商品(SKU)主键 */
    private Long skuId;

    /** SKU 订单行主键(成交明细行, 幂等键与明细追溯用) */
    private Long skuOrderId;

    /** 销量(件) */
    private Integer salesCount;

    /** 销售额(元)
     * @ext 口径 = C 端用户付款金额(事件 goodsAmountCent = 销售单价 × 件数), 分→元 movePointLeft(2)
     */
    private BigDecimal salesAmount;
}