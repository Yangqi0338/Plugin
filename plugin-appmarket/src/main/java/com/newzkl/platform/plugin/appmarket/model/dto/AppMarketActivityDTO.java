package com.newzkl.platform.plugin.appmarket.model.dto;

import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 应用活动展示/持久化对象
 *
 * @author noah
 */
@Data
public class AppMarketActivityDTO {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 应用类型
     */
    private AppMarketEnum.AppType appType;

    /**
     * 活动名称
     */
    private String name;

    /**
     * 状态
     */
    private AppMarketEnum.Status status;

    /**
     * 详细配置
     */
    private AppMarketActivityConfig detailConfig;

    /**
     * 类型基础配置
     * @ext 仅详情组装返回, 不落活动表
     */
    private AppMarketBaseConfig baseConfig;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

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
