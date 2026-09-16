package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 供应商·待办事项宽表(状态补偿增量, SUM = 当前存量)
 *
 * <p>字段 = 供应商工作台「待办事项」卡片 5 项, 全为"当前值"类指标: 宽表行是增量 delta,
 * 查询侧按 {@code TOTAL}(实时 + 全量日表)做 SUM 还原存量。写入侧(后续步骤)按事件写 ±增量:
 * 等待发货(支付 +1 / 发货 -1)、售后单(售后 +1 / 处理完 -1)、库存紧张(变紧张 +1 / 解除 -1)、
 * 商品售罄(变售罄 +1 / 补货 -1)、待审核工单(提交 +1 / 审核完成 -1)。</p>
 *
 * <p>本步只做查询侧与表结构: 无写入方时 SUM 恒为空, 接口返回各字段 null。</p>
 *
 * <p>表名(由 {@code @BITableName} + 实体名生成):
 * 实时表 {@code dws_realtime_supplier_supplier_todo} | 日表 {@code dws_day_supplier_supplier_todo},
 * 两张表由 {@code BiTableAutoDdl} 启动时自动建, 并已在 {@code DwsDayArchiveTask.WIDE_TABLES} 登记归档</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.SUPPLIER)
public class SupplierTodoDO extends BIBaseDO {

    /** 等待发货数量(支付+1, 发货-1) */
    private Integer waitDeliveryCount;

    /** 售后单数量(发起售后+1, 售后完结-1) */
    private Integer afterSaleCount;

    /** TODO 咱无 库存紧张数量(变紧张+1, 解除-1) */
    private Integer stockWarnCount;

    /** TODO 咱无 商品售罄数量(变售罄+1, 补货-1) */
    private Integer soldOutCount;

    /** 待审核工单数量(提交+1, 审核完成-1) */
    private Integer pendingWorkOrderCount;
}
