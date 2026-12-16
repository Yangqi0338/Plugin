package com.newzkl.platform.plugin.bi.model.enums;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * MMT 首页统计周期
 */
@Getter
@AllArgsConstructor
public enum MmtHomePeriod {

    /** 今日 */
    TODAY(1, "今日"),
    /** 近 7 天 */
    LAST_7_DAYS(7, "近7天"),
    /** 近 30 天 */
    LAST_30_DAYS(30, "近30天"),
    ;

    /** 周期天数(含今日) */
    private final int days;

    /** 周期描述 */
    private final String value;

    /**
     * 按名称解析周期
     *
     * @param value 周期名称
     * @return 匹配周期
     */
    @JsonCreator
    public static MmtHomePeriod from(String value) {
        if (StrUtil.isBlank(value)) {
            return TODAY;
        }
        return Arrays.stream(values())
                .filter(period -> period.name().equalsIgnoreCase(value))
                .findFirst()
                .orElseGet(() -> ThrowsException.exception(BaseErrorCode.PARAM, "非法统计周期: " + value));
    }
}
