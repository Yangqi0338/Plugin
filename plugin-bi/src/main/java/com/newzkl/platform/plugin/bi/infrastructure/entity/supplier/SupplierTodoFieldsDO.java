package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 供应商待办宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class SupplierTodoFieldsDO extends BIBaseDO {
    /** 等待发货数量 */
    protected Integer waitDeliveryCount;
    /** 售后单数量 */
    protected Integer afterSaleCount;
    /** 库存预警数量 */
    protected Integer stockWarnCount;
    /** 商品售罄数量 */
    protected Integer soldOutCount;
    /** 待审核工单数量 */
    protected Integer pendingWorkOrderCount;
}
