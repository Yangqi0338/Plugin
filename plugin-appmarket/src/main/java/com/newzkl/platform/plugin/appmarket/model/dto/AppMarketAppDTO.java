package com.newzkl.platform.plugin.appmarket.model.dto;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 应用市场应用展示/持久化对象
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppMarketAppDTO extends BaseDTO {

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
     * 详细配置
     */
    private AppMarketAppDetailConfig detailConfig;

    /**
     * 类型基础配置
     * @ext 仅详情组装返回, 不落应用表
     */
    private AppMarketBaseConfig baseConfig;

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
