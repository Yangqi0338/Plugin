package com.newzkl.platform.plugin.bi.model.dto.platform;

import com.newzkl.platform.plugin.bi.model.enums.WorkbenchStatTypeEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * AI 工作台统计卡片演示配置 DTO
 *
 * <p>一行 = 一个统计卡片的演示值, demoValue 叠加在真实值上展示</p>
 */
@Data
public class WorkbenchStatConfigDTO implements Serializable {

    /**
     * 数据类型
     */
    private WorkbenchStatTypeEnum typeCode;

    /**
     * 演示值 (叠加在真实值之上展示)
     */
    private Long demoValue;

    /**
     * 排序号
     *
     * @ext 默认取枚举 ordinal
     */
    private Integer sort;
}
