package com.newzkl.platform.plugin.bi.model.enums;

import com.newzkl.platform.base.common.core.model.exception.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * BI 插件错误码
 *
 * <p>号段 6100-6199</p>
 */
@Getter
@AllArgsConstructor
public enum BiErrorCode implements ErrorCode {

    /** 区块数据暂不可用 */
    MMT_HOME_DATA_UNAVAILABLE(6100, "{}数据暂不可用"),
    ;

    private final Integer code;
    private final String message;
}
