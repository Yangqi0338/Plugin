package com.newzkl.platform.plugin.appmarket.model.dto;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 应用市场应用列表项
 *
 * <p>分页只返回应用摘要, 详细配置与类型基础配置仅由详情接口返回</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppMarketAppListDTO extends BaseDTO {

    /**
     * 应用类型
     */
    private AppMarketEnum.AppType appType;

    /**
     * 应用名称
     */
    private String name;

    /**
     * 应用说明
     * @ext 可空, 不限长度
     */
    private String description;

    /**
     * 状态
     */
    private CommonEnum.YesOrNo status;

    /**
     * 生效时间
     */
    private LocalDateTime effectiveTime;

    /**
     * 应用类型名称
     *
     * @return 类型名称, 类型为空时返回 null
     */
    public String getAppTypeName() {
        return appType == null ? null : appType.getValue();
    }

    /**
     * 状态名称
     *
     * @return 状态名称, 状态为空时返回 null
     */
    public String getStatusName() {
        return status == null ? null : status.getValue();
    }
}
