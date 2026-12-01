package com.newzkl.platform.plugin.activity.model.dto;

import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.Arrays;
import java.util.List;

/**
 * CCI 分销活动售后限制标记
 *
 * <p>以 JSON 串存于 {@code cci_activity.refund_flags}, 四项均为 true 表示该项售后/取消被禁用;
 * 下单时随活动快照转 {@link CciActivityEnum.RefundFlag} code list 落订单 refundLimitList</p>
 *
 * @author noah
 */
@Data
public class CciRefundFlags implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 不支持取消订单
     */
    private Boolean noCancel;

    /**
     * 不支持仅退款
     */
    private Boolean noRefundOnly;

    /**
     * 不支持换货
     */
    private Boolean noExchange;

    /**
     * 不支持退货退款
     */
    private Boolean noReturnRefund;

    /**
     * 转限制项枚举 list
     *
     * @return true 项对应的 {@link CciActivityEnum.RefundFlag} 集合, 全未配置时为空 list
     */
    public List<CciActivityEnum.RefundFlag> toFlagList() {
        return Arrays.stream(CciActivityEnum.RefundFlag.values())
                .filter(it -> switch (it) {
                    case NO_CANCEL -> Boolean.TRUE.equals(noCancel);
                    case NO_REFUND_ONLY -> Boolean.TRUE.equals(noRefundOnly);
                    case NO_EXCHANGE -> Boolean.TRUE.equals(noExchange);
                    case NO_RETURN_REFUND -> Boolean.TRUE.equals(noReturnRefund);
                })
                .toList();
    }
}
