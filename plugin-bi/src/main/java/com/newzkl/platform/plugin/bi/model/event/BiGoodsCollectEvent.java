package com.newzkl.platform.plugin.bi.model.event;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 门店商品收藏事件(BI 侧镜像)
 *
 * <p>BI 侧镜像 user 域的 {@code GoodsCollectEvent}, 按字段名反序列化, 只保留统计需要的字段;
 * 语义 = 收藏成功 +1 (只加不减, 取消收藏不投递), 按 eventId 幂等</p>
 */
@Data
public class BiGoodsCollectEvent implements Serializable {

    /**
     * 收藏记录主键 (业务事实主键)
     */
    private Long collectId;

    /**
     * 归属门店id
     */
    private Long storeId;

    /**
     * 归属渠道商账号 (门店流量宽表主体隔离 user_id)
     */
    private Long channelId;

    /**
     * 商品 SPU 主键
     */
    private Long spuId;

    /**
     * 商品 SKU 主键
     */
    private Long skuId;

    /**
     * 收藏人会员账号 (去重主体 objectId)
     */
    private Long accountId;

    /**
     * 业务真实发生时间(收藏成功时刻, 由生产方携带)
     */
    private LocalDateTime occurredAt;
}
