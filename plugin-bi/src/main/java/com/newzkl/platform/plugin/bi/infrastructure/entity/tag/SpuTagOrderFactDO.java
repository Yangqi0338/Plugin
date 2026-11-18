package com.newzkl.platform.plugin.bi.infrastructure.entity.tag;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseIdDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * SPU 统计标签订单事实
 *
 * <p>一行 = 一笔订单的一个 SPU，支付时写入，退款与售后状态在后续事件中累计。
 * 只服务标签计算，不进入 BI 看板宽表。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("bi_spu_tag_order_fact")
@TableIndexes({
        @TableIndex(name = "uk_tag_fact_order_spu", fields = {"orderId", "spuId"}, type = IndexTypeEnum.UNIQUE),
        @TableIndex(name = "idx_tag_fact_spu_date", fields = {"spuId", "bizDate"})
})
public class SpuTagOrderFactDO extends BaseIdDO {
    /**
     * 订单主键
     */
    @ColumnNotNull
    private Long orderId;
    /**
     * 交易单号
     */
    @ColumnType(value = MysqlTypeConstant.VARCHAR, length = 64)
    private String orderNo;
    /**
     * 平台原始商品主键
     */
    @ColumnNotNull
    private Long spuId;
    /**
     * 支付日期，统计窗口归属
     */
    @ColumnNotNull
    @Index(name = "idx_tag_fact_biz_date")
    private LocalDate bizDate;
    /**
     * 下单件数
     */
    @ColumnNotNull
    private Integer orderedCount;
    /**
     * 已退款件数
     */
    @ColumnNotNull
    private Integer refundedCount;
    /**
     * 是否全额退款: 1 是, 0 否
     */
    @ColumnNotNull
    private Integer fullRefund;
    /**
     * 售后进行中: 1 是, 0 否
     */
    @ColumnNotNull
    private Integer afterSaleStatus;
    /**
     * 最近一次售后发起日期
     */
    private LocalDate afterSaleDate;
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
