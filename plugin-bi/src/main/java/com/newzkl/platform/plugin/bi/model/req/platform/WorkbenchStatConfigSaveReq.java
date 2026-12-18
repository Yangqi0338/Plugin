package com.newzkl.platform.plugin.bi.model.req.platform;

import com.newzkl.platform.plugin.bi.model.enums.WorkbenchStatTypeEnum;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * AI 工作台统计卡片演示配置保存请求
 *
 * <p>逐项保存: 提交的类型覆盖演示值, 未提交的类型不受影响; 保存即生效</p>
 */
@Data
public class WorkbenchStatConfigSaveReq implements Serializable {

    /**
     * 逐卡片配置项列表
     */
    @NotEmpty
    @Valid
    private List<Item> items;

    /**
     * 单卡片配置项
     */
    @Data
    public static class Item implements Serializable {

        /**
         * 数据类型
         */
        @NotNull
        private WorkbenchStatTypeEnum typeCode;

        /**
         * 演示值 (保存后作为新的展示叠加值)
         */
        @NotNull
        @Min(value = 0, message = "演示数据值不能为负数")
        private Long demoValue;
    }
}
