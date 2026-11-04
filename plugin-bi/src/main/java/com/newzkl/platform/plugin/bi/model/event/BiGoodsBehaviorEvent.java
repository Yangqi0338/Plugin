package com.newzkl.platform.plugin.bi.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 商品访问/点击行为事件(BI 侧镜像)
 *
 * <p>生产端必须携带供应商归属、商品维度与稳定的访客标识</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiGoodsBehaviorEvent implements Serializable {

    /** 供应商账号 */
    private Long supplierId;

    /** SPU 主键 */
    private Long spuId;

    /** SKU 主键 */
    private Long skuId;

    /** 访客标识(会员/设备/openId) */
    private String visitorId;

    /** 行为类型 VISIT / CLICK */
    private String behaviorType;

    /** 业务真实发生时间 */
    private LocalDateTime occurredAt;
}
