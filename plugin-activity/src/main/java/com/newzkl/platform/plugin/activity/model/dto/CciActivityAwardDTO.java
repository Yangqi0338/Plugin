package com.newzkl.platform.plugin.activity.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * CCI 分销活动奖励配置项
 *
 * <p>以 JSON 列存于 {@code cci_activity.awards}, 一代际一项, 随活动主档整体读写</p>
 *
 * @author noah
 */
@Data
public class CciActivityAwardDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 代际
     * @ext 0=下单人(自返奖励), 1=直接上级(直推奖), 2-4=间接上级(团队奖)
     */
    private Integer generation;

    /**
     * 等级名称
     */
    private String roleName;

    /**
     * 奖项名称
     */
    private String awardName;

    /**
     * 佣金奖励值
     * @ext 余额奖励按 commissionUnit 折算: PERCENT 时为比例数 (余额奖励 = 订单商品金额 × 值 / 100), FIXED 时为余额奖励金额
     */
    private BigDecimal commissionRate;

    /**
     * 佣金奖励单位
     * @ext PERCENT=百分比, FIXED=固定值; 存量数据缺省按 PERCENT
     */
    private CciActivityEnum.AwardUnit commissionUnit;

    /**
     * CCI 奖励值 (固定口径)
     * @ext cciUnit=FIXED 时生效, 为固定奖励个数 (与现金 1:1 计价); PERCENT 口径见 cciRate
     */
    private Money cciAmount;

    /**
     * CCI 奖励比例数 (%)
     * @ext 仅 cciUnit=PERCENT 时使用, CCI 个数 = 订单商品金额 × 值 / 100; FIXED 口径见 cciAmount
     */
    private BigDecimal cciRate;

    /**
     * CCI 奖励单位
     * @ext FIXED=固定值, PERCENT=百分比; 存量数据缺省按 FIXED
     */
    private CciActivityEnum.AwardUnit cciUnit;
}
