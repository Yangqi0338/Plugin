package com.newzkl.platform.plugin.bi.model.event;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 结算完成事件
 *
 * <p>BI 侧镜像 order 域的 {@code SettleDoneEvent}, 只保留统计需要的字段, 按字段名反序列化；
 * 一条消息等价于该供应商本月结算金额 +结算金额</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiSettleDoneEvent implements Serializable {

    /**
     * 结算单主键
     */
    private Long settleRecordId;

    /**
     * 归属供应商账号
     * @ext 结算单本身即供应商维度, 消费侧据此归集到该主体的宽表行, 不再反查订单域
     */
    private Long supplierId;

    /** 结算金额
     * @ext 生产方负载为 Money(元数值), 反序列化按元解读
     */
    private Money settleAmount;

    /**
     * 业务真实发生时间(结算单生成时刻, 由生产方携带)
     */
    private LocalDateTime occurredAt;
}
