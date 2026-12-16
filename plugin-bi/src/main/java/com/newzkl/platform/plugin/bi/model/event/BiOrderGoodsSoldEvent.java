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
 * 订单商品售出事件(BI 侧镜像)
 *
 * <p>BI 侧镜像 order 域的 {@code OrderGoodsSoldEvent}, 按字段名反序列化, 只保留统计需要的字段。
 * 语义 = 订单全部支付成功, 整单一条消息; 渠道维/供应商维/商品维都由消费侧从负载自行归集</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiOrderGoodsSoldEvent implements Serializable {

    /** 订单主键 */
    private Long orderId;

    /** 交易单号 */
    private String orderNo;

    /** 下单主体账号(渠道商) */
    private Long channelId;

    /** 下单会员账号 */
    private Long memberId;

    /** 归属门店主键 */
    private Long storeId;

    /** 订单类型，用于区分会员订单与渠道商采购单 */
    private OrderEnum.OrderType orderType;

    /** 业务真实发生时间(支付成功时刻, 由生产方携带) */
    private LocalDateTime occurredAt;

    /** 视频营销来源ID */
    private Long videoId;

    /** 订单实付金额 */
    private Money payAmount;

    /** 售出明细(每行 = 一个 SKU 订单行) */
    private List<BiOrderGoodsSoldItem> orderItemList;
}