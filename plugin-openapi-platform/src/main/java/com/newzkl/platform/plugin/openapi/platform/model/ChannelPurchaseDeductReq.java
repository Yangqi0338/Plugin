package com.newzkl.platform.plugin.openapi.platform.model;

import com.newzkl.platform.base.common.core.model.money.Money;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import java.io.Serializable;

/**
 * 渠道采购金扣减请求
 *
 * @author KC
 */
@Data
public class ChannelPurchaseDeductReq implements Serializable {

    /**
     * 分发侧订单号，用于同一渠道内的扣款幂等
     */
    @NotBlank
    private String orderNo;

    /**
     * 订单供应商货款，单位为分
     */
    @NotNull
    @PositiveOrZero
    private Money amount;
}
