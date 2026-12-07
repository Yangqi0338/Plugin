package com.newzkl.platform.plugin.appmarket.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 应用市场业绩记录
 *
 * <p>订单级业绩归属事实, 行存在即代表写入时点具备店主资格</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppMarketPerformanceDTO extends BaseDTO {

    /**
     * 订单主键
     */
    private Long orderId;

    /**
     * 交易单号
     */
    private String orderNo;

    /**
     * 应用ID
     */
    private Long appId;

    /**
     * 应用类型快照
     */
    private AppMarketEnum.AppType appType;

    /**
     * 业务事件号
     * @ext 支付取订单ID, 退款冲正取退款单ID
     */
    private String eventId;

    /**
     * 业绩来源
     */
    private AppMarketEnum.PerformanceSource source;

    /**
     * 业绩类型
     */
    private AppMarketEnum.PerformanceType perfType;

    /**
     * 下单人账号
     */
    private Long buyerAccountId;

    /**
     * 业绩归属人账号
     */
    private Long benefitAccountId;

    /**
     * 业绩金额
     * @ext 分单位, 退款冲正为负数
     */
    private Money amount;

    /**
     * 订单支付时间
     */
    private LocalDateTime payTime;

    /**
     * 结算周期
     * @ext 格式 yyyy-MM, 由支付时间推导
     */
    private String billMonth;

    /**
     * 冲正的原业绩记录ID
     * @ext 支付行为空
     */
    private Long reversalOfId;
}
