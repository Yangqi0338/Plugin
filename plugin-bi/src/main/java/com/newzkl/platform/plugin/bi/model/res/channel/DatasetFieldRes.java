package com.newzkl.platform.plugin.bi.model.res.channel;

import lombok.Data;

import java.io.Serializable;

/**
 * 数据记录行展示字段出参 (fieldName 英文字段名 + label 中文名 + 已脱敏 value)
 *
 * <p>value 由后端按原型脱敏规则出码, 明文不出网; value 为 null 时前端按 "-" 兜底;
 * fieldName 与前端静态字段目录的英文字段名对齐, 供前端按名取值</p>
 */
@Data
public class DatasetFieldRes implements Serializable {

    /**
     * 字段名 (英文, 数据集内唯一)
     */
    private String fieldName;

    /**
     * 字段中文名 (与原型明细行字段目录一致)
     */
    private String label;

    /**
     * 字段值 (已按规则脱敏, 缺失为 null)
     */
    private String value;

    /**
     * 构造脱敏展示字段
     *
     * @param fieldName 英文字段名
     * @param label     字段中文名
     * @param value     已脱敏字段值 (缺失传 null)
     */
    public DatasetFieldRes(String fieldName, String label, String value) {
        this.fieldName = fieldName;
        this.label = label;
        this.value = value;
    }
}
