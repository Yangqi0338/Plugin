package com.newzkl.platform.plugin.bi.infrastructure.entity.partner;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

/** 服务商首页宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class PartnerHomeFieldsDO extends BIBaseDO {
    /** 在架资源服务数 */
    protected Integer onShelfServiceCount;
    /** 本月新增数 */
    protected Integer monthNewCount;
    /** 累计调用数 */
    protected Integer totalCallCount;
    /** 覆盖渠道数 */
    protected Integer coveredChannelCount;
    /** 本月分润收入 */
    protected Money monthRevenue;
    /** 资源合规通过率 */
    protected BigDecimal complianceRate;
}
