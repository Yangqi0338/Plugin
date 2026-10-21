package com.newzkl.platform.plugin.audit.model.res;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.audit.model.dto.PromiseFlow;
import lombok.Data;

import java.io.Serializable;

/**
 * 供应商保证金待缴信息出参 (9308)
 *
 * <p>供应商端"待缴金额/待缴单"卡片: 应付金额取自 supplier 主数据
 * ({@code shouldPromisePayAmount}), 待缴单为审核通过后平台预建的 CUSTOM 流水;
 * 最近一条流水用于展示审核中/被拒原因/已缴等状态。</p>
 *
 * @author KC
 */
@Data
public class PromisePendingRes implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 供应商账号ID
     */
    private Long accountId;

    /**
     * 应付保证金金额 (supplier.shouldPromisePayAmount, 未配置为 null)
     */
    private Money shouldPromisePayAmount;

    /**
     * 当前待缴单 (auditState=CUSTOM), 无则 null
     */
    private PromiseFlow pendingFlow;

    /**
     * 最新一条保证金流水 (CUSTOM/FAIL/AUDITING/SUCCESS, FAIL 含拒绝原因), 无则 null
     */
    private PromiseFlow latestFlow;
}
