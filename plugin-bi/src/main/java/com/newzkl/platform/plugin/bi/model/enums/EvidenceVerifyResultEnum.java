package com.newzkl.platform.plugin.bi.model.enums;

import lombok.Getter;

/**
 * 核验结果
 *
 * <p>使用 1/2 而非 0/1, 避免与数据库 null(无结果) 混淆。</p>
 */
@Getter
public enum EvidenceVerifyResultEnum {

    PASS(1, "通过"),

    FAIL(2, "异常拦截");

    /** 结果码 */
    private final int code;

    /** 展示名称 */
    private final String desc;

    EvidenceVerifyResultEnum(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 按码解析枚举
     *
     * @param code 结果码
     * @return 对应枚举; 空码或无匹配返回 null
     */
    public static EvidenceVerifyResultEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (EvidenceVerifyResultEnum result : values()) {
            if (result.code == code) {
                return result;
            }
        }
        return null;
    }
}
