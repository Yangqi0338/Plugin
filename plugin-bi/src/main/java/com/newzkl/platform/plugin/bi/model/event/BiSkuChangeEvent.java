package com.newzkl.platform.plugin.bi.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 商品 SKU 变更事件
 *
 * <p>BI 侧镜像 goods 域的 {@code SkuEditEvent}, 只保留统计需要的字段, 按字段名反序列化；
 * SKU 新增与 SKU 删除共用本负载, 动作由 tag 区分, 故两个事件各配一个消费者</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiSkuChangeEvent implements Serializable {

    /**
     * SPU 主键
     */
    private Long spuId;

    /**
     * 供应商账号(归属主体)
     * @ext 由生产方随事件携带, 消费侧据此归集到该主体的宽表行, 不再反查商品域
     */
    private Long accountId;

    /**
     * SKU 主键集合
     */
    private List<Long> skuIdList;

    /**
     * 业务真实发生时间(由生产方携带)
     */
    private LocalDateTime occurredAt;
}
