package com.newzkl.platform.plugin.appmarket.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

import java.time.LocalDateTime;

/**
 * 应用市场业绩记录
 *
 * <p>订单级业绩归属事实与支付时点门店资格快照; 唯一键承担支付事件重投幂等</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(value = "appmarket_performance_record", autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_performance", type = IndexTypeEnum.UNIQUE,
                fields = {"eventId", "appId", "perfType", "benefitAccountId", "source", "delFlag"}),
        @TableIndex(name = "idx_app_month", fields = {"appType", "billMonth"}),
        @TableIndex(name = "idx_month_benefit", fields = {"appType", "billMonth", "benefitAccountId"}),
        @TableIndex(name = "idx_benefit_pay", fields = {"benefitAccountId", "payTime"}),
        @TableIndex(name = "idx_buyer_pay", fields = {"buyerAccountId", "payTime"})
})
public class AppMarketPerformanceRecordDO extends BaseDO {

    /**
     * 订单主键
     */
    @ColumnNotNull
    private Long orderId;

    /**
     * 交易单号
     */
    @ColumnType(length = 32)
    private String orderNo;

    /**
     * 应用ID
     */
    @ColumnNotNull
    private Long appId;

    /**
     * 应用类型快照
     */
    @ColumnNotNull
    private AppMarketEnum.AppType appType;

    /**
     * 业务事件号
     * @ext 支付取订单ID, 退款冲正取退款单ID
     */
    @ColumnNotNull
    @ColumnType(length = 64)
    private String eventId;

    /**
     * 业绩来源
     */
    @ColumnNotNull
    private AppMarketEnum.PerformanceSource source;

    /**
     * 业绩类型
     */
    @ColumnNotNull
    private AppMarketEnum.PerformanceType perfType;

    /**
     * 下单人账号
     */
    @ColumnNotNull
    private Long buyerAccountId;

    /**
     * 业绩归属人账号
     */
    @ColumnNotNull
    private Long benefitAccountId;

    /**
     * 业绩金额
     * @ext 分单位, 退款冲正为负数
     */
    @ColumnNotNull
    private Money amount;

    /**
     * 订单支付时间
     */
    @ColumnNotNull
    private LocalDateTime payTime;

    /**
     * 结算周期
     * @ext 格式 yyyy-MM, 由支付时间推导
     */
    @ColumnNotNull
    @ColumnType(length = 7)
    private String billMonth;

    /**
     * 冲正的原业绩记录ID
     * @ext 支付行为空
     */
    private Long reversalOfId;
}
