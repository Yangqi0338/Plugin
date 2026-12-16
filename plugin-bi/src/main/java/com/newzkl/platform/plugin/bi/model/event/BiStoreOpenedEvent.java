package com.newzkl.platform.plugin.bi.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 门店开业事件(BI 侧镜像)
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiStoreOpenedEvent implements Serializable {

    /** 门店主键 */
    private Long storeId;

    /** 门店所属渠道商账号 */
    private Long channelId;

    /** 业务真实发生时间(门店开业时刻) */
    private LocalDateTime occurredAt;
}
