package com.newzkl.platform.plugin.audit.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 商品信息修改审核通过事件
 *
 * <p>上链存证节点 GOODS_MODIFY 数据来源: 仅主体信息修改工单(SPU_BASE)审批通过且主数据
 * 变更落库后发布, 其他工单类型(SKU/上下架/属性)不发布。{@code workTableId} 为工单主键,
 * 即上链 bizNo——每次修改工单唯一, 同商品二次修改生成新工单产生新存证。</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SpuModifyAuditPassEvent implements Serializable {

    /**
     * 工单主键(即上链 bizNo, 每次修改唯一)
     */
    private Long workTableId;

    /**
     * 商品主键(聚合编号口径, 同商品多次修改可按商品聚合)
     */
    private Long spuId;

    /**
     * 业务真实发生时间(审批通过时刻)
     */
    private LocalDateTime occurredAt;
}
