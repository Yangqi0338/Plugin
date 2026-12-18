package com.newzkl.platform.plugin.bi.model.event;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 退款成功事件(BI 侧镜像)
 *
 * <p>BI 侧镜像 order 域的 {@code RefundPassEvent}, 按字段名反序列化; 含供应商、原订单与退款明细</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiRefundPassEvent implements Serializable {

    /** 售后单ID */
    private Long id;

    /** 订单号 */
    private String orderNo;

    /** 订单主键 */
    private Long orderId;

    /** 渠道商ID */
    private Long channelId;

    /** 订单类型，用于区分会员订单与渠道商采购单 */
    private OrderEnum.OrderType orderType;

    /** 供应商ID */
    private Long supplierId;

    /** 订单归属门店 */
    private Long storeId;

    /** 退款金额 */
    private Money refundAmount;

    /** 货款退款合计 */
    private Money supplierAmount;

    /** 业务真实发生时间(退款成功时刻) */
    private LocalDateTime occurredAt;

    /** 视频营销来源ID */
    private Long videoId;

    /** 退款明细 */
    private List<BiRefundItem> item;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class BiRefundItem implements Serializable {
        /** SKU 订单行主键 */
        private Long skuOrderId;
        /** SPU 主键 */
        private Long spuId;
        /** SKU 主键 */
        private Long skuId;
        /** 退款数量 */
        private Integer count;
        /** 供应商货款退款金额 */
        private Money supplierAmount;
        /** 品牌快照 */
        private Long brandId;
    }
}
