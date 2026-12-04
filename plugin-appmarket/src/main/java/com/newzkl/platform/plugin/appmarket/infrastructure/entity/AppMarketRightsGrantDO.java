package com.newzkl.platform.plugin.appmarket.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

import java.time.LocalDateTime;

/**
 * 权益发放台账
 *
 * <p>一行一账号 × 权益类型, 只记首次获得来源; 唯一键 uk_account_right 承担重复发放幂等</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(value = "appmarket_rights_grant", autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_account_right", type = IndexTypeEnum.UNIQUE,
                fields = {"accountId", "rightType", "delFlag"})
})
public class AppMarketRightsGrantDO extends BaseDO {

    /**
     * 获权账号
     */
    @ColumnNotNull
    private Long accountId;

    /**
     * 权益类型
     */
    @Index
    @ColumnNotNull
    private AppMarketEnum.RightsType rightType;

    /**
     * 来源应用类型
     */
    private AppMarketEnum.AppType sourceAppType;

    /**
     * 来源应用ID
     */
    private Long sourceAppId;

    /**
     * 来源订单ID
     * @ext 手工/导入来源可空
     */
    private Long orderId;

    /**
     * 获得来源方式
     */
    @ColumnNotNull
    private AppMarketEnum.GrantSource source;

    /**
     * 获得时间
     */
    @ColumnNotNull
    private LocalDateTime grantTime;
}
