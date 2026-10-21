package com.newzkl.platform.plugin.bi.model.res.admin;

import lombok.Data;

import java.io.Serializable;

/**
 * AI 智能中心 - 今日调用次数
 *
 * <p>只读实时宽表(今日), 不含历史日表</p>
 */
@Data
public class AiTodayCallCountRes implements Serializable {

    /** 今日调用次数(次)
     */
    private Integer callCount;
}
