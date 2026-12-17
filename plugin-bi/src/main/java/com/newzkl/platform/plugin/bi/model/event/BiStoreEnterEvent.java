package com.newzkl.platform.plugin.bi.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 门店创建事件(BI 独立负载类, 字段与生产端 {@code StoreOpenedEvent} 同名按名反序列化)
 *
 * <p>消费端固定写 admin 端宽表, 计入数字底座「接入经营主体」门店主体。
 * 归属主体 = {@code storeId}(新门店id)。</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiStoreEnterEvent implements Serializable {

    /** 新门店id(归属主体) */
    private Long storeId;

    /** 业务真实发生时间(门店创建时刻, 由生产方携带) */
    private LocalDateTime occurredAt;
}
