package com.newzkl.platform.plugin.appmarket.model.dto;

import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 权益发放台账
 *
 * <p>一行一账号 × 权益类型, 只记首次获得来源; 重购与重复发放不新增记录</p>
 *
 * @author noah
 */
@Data
public class AppMarketRightsGrantDTO {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 获权账号
     */
    private Long accountId;

    /**
     * 权益类型
     */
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
    private AppMarketEnum.GrantSource source;

    /**
     * 获得时间
     */
    private LocalDateTime grantTime;
}
