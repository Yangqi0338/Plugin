package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 商品销售宽表(通用, SKU 粒度)
 *
 * <p>一行 = 一笔成交的一个 SKU 行(增量 delta, 查询侧 SUM 还原), 维度列同时承载
 * 供应商归属({@code supplierId})与渠道归属({@code channelId}), 故**一张表可支撑多端查询**:
 * 平台商品中心按 {@code spuId} 分组且不筛主体、供应商按 {@code supplierId} 过滤、渠道商按 {@code channelId} 过滤;
 * SPU 销量由 SKU 行聚合而得</p>
 *
 * <p>本表为平台全局事实, 不按账号主体分表, 故 {@code userId} 恒空; 端隔离由查询侧按维度列施加。
 * 金额单位为元(写入侧由分换算 movePointLeft(2))</p>
 *
 * <p>表名(由 {@code @BITableName} + 实体名生成): 实时表 {@code dws_realtime_admin_goods_sales} |
 * 日表 {@code dws_day_admin_goods_sales}; 两张表由 {@code BiTableAutoDdl} 启动时自动建,
 * 并已在 {@code DwsDayArchiveTask.WIDE_TABLES} 登记归档</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.ADMIN)
public class GoodsSalesDO extends BIBaseDO {

    /** SKU 订单行主键(成交明细行, 幂等键与明细追溯用) */
    private Long skuOrderId;

    /** 商品(SPU)主键 */
    private Long spuId;

    /** 商品(SKU)主键 */
    private Long skuId;

    /** 归属供应商账号
     * @ext 供应商端查询按本列过滤主体
     */
    private Long supplierId;

    /** 归属渠道商账号
     * @ext 取自下单主体(订单头), 渠道商端查询按本列过滤主体
     */
    private Long channelId;

    /** 销量(件) */
    private Integer salesCount;

    /** 货款金额(元)
     * @ext 供货方口径成交额(事件 supplierAmountCent), 分→元 movePointLeft(2)
     */
    private BigDecimal supplyAmount;

    /** C 端用户付款金额(元)
     * @ext C 端成交额口径(事件 goodsAmountCent = 销售单价 × 件数), 分→元 movePointLeft(2)
     */
    private BigDecimal payAmount;
}