package com.newzkl.platform.plugin.activity.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 合伙人活动配置
 *
 * <p>以 JSON 列存于 {@code cci_activity.partner_config}, 仅活动类型为 PARTNER 时存在</p>
 *
 * @author noah
 */
@Data
public class CciPartnerActivityConfigDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 购买门槛金额
     * @ext 用户购买活动商品订单总额达到该值后获得合伙人身份
     */
    @NotNull(message = "门槛金额不能为空")
    private Money thresholdAmount;

    /**
     * CCI 比例配置
     * @ext 代际 0-4, 当前可只配代际 0
     */
    @NotEmpty(message = "CCI比例配置不能为空")
    @Valid
    private List<CciGenerationRateDTO> cciRates;

    /**
     * 分佣比例配置
     * @ext 代际 1-4, 每代独立
     */
    @NotEmpty(message = "分佣比例配置不能为空")
    @Valid
    private List<CciGenerationRateDTO> commissionRates;

    /**
     * 分红比例
     * @ext 活动月营收用于分红的百分比, 取值 0-100
     */
    @NotNull(message = "分红比例不能为空")
    private BigDecimal dividendRate;

    /**
     * 分红算法参数
     * @ext 预留占位, 后续算法参数序列化后随活动配置落库
     */
    private CciDividendAlgorithmDTO dividendAlgorithm;
}
