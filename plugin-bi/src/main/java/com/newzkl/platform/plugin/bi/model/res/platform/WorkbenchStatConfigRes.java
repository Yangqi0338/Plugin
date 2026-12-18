package com.newzkl.platform.plugin.bi.model.res.platform;

import com.newzkl.platform.plugin.bi.model.enums.WorkbenchStatTypeEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * AI 工作台统计卡片演示配置出参 (配置页逐卡片一行)
 */
@Data
public class WorkbenchStatConfigRes implements Serializable {

    /**
     * 数据类型
     */
    private WorkbenchStatTypeEnum typeCode;

    /**
     * 卡片名
     */
    private String label;

    /**
     * 真实值 (实时聚合, 无数据为 0)
     */
    private Long realValue;

    /**
     * 演示值 (后台配置, 叠加在真实值上)
     */
    private Long demoValue;

    /**
     * 展示值 (真实 + 演示, 即当前接口实际返回值)
     */
    private Long displayValue;
}
