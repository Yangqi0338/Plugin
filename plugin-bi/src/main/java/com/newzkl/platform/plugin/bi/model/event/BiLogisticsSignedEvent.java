package com.newzkl.platform.plugin.bi.model.event;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订单物流签收事件(BI 侧镜像)
 *
 * <p>BI 侧镜像 order 域的 {@code LogisticsSignedEvent}, 按字段名反序列化, 只保留统计需要的字段;
 * 一个运单号一条消息, 重复投递由 eventId 幂等兜底</p>
 */
@Data
public class BiLogisticsSignedEvent implements Serializable {

    /**
     * 交易单主键
     */
    private Long orderId;

    /**
     * 交易单号
     */
    private String orderNo;

    /**
     * 快递单号 (事件业务键, 一包裹一条)
     */
    private String expressNo;

    /**
     * 归属渠道商账号 (门店流量宽表主体隔离 user_id)
     */
    private Long channelId;

    /**
     * 物流签收时间 (取轨迹末节点时间, 解析失败取扫描时刻)
     */
    private LocalDateTime signedAt;

    /**
     * 归属门店id
     * @ext 交易单首个 SKU 行所在门店, 订单无门店维度时为 null, 订阅方按空值跳过门店维度落表
     */
    private Long storeId;
}
