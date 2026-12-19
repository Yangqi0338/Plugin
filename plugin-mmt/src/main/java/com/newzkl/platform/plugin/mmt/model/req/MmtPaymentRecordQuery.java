package com.newzkl.platform.plugin.mmt.model.req;

import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * MMT 全量支付记录分页查询入参
 */
@Data
public class MmtPaymentRecordQuery {

    /**
     * 消费类型
     */
    @NotNull(message = "消费类型不能为空")
    private EarningsEnum.ConsumeType consumeType;

    /**
     * 订单号
     */
    private String orderNo;

    /**
     * 支付状态
     */
    private PaymentEnum.PayState payState;

    /**
     * 支付开始时间
     */
    private LocalDateTime payTimeStart;

    /**
     * 支付结束时间
     */
    private LocalDateTime payTimeEnd;

    /**
     * 当前页
     */
    private Integer pageNo;

    /**
     * 每页数量
     */
    private Integer pageSize;
}
