package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 供应商商品销售宽表(SPU 粒度)
 *
 * <p>一行 = 一个商品(SPU)的销售累计: 宽表行是增量 delta, 查询侧按 {@code spu_id} 分组 SUM 还原;
 * 排行由 SQL 侧 {@code order by} 配合合并后内存重排取 TOP-N, **本表不存 rank**
 * (与 admin 端 {@code GoodsRankDO} 同构)</p>
 *
 * <p>正向成交已迁至通用商品销售宽表 {@code GoodsSalesDO}(SKU 粒度、三端共用), 本表当前只承接
 * 退款回退的负增量, 属**待废弃**表: 待退款回退接入通用表后即可删除</p>
 *
 * <p>表名(由 {@code @BITableName} + 实体名生成): 实时表
 * {@code dws_realtime_supplier_supplier_goods_sales} | 日表 {@code dws_day_supplier_supplier_goods_sales};
 * 两张表由 {@code BiTableAutoDdl} 启动时自动建, 并已在 {@code DwsDayArchiveTask.WIDE_TABLES} 登记归档</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.SUPPLIER)
public class SupplierGoodsSalesDO extends BIBaseDO {

    /** 商品ID(SPU) */
    private Long spuId;

    /** 销量(件): 销售成功 +count, 退货/退款成功 -count(写入侧口径, 由后续任务落地) */
    private Integer salesCount;

    /** 销售额(元): 单位与 admin 端 GoodsRankDO 对齐, 写入侧由"分"换算(movePointLeft(2)) */
    private BigDecimal salesAmount;
}
