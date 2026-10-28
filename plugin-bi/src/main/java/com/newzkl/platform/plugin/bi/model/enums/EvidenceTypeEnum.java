package com.newzkl.platform.plugin.bi.model.enums;

import lombok.Getter;

/**
 * 存证业务类型
 *
 * <p>码值与描述待产品确认后补充; 当前为空占位, 查询侧按码返回, 名称为空。</p>
 */
@Getter
public enum EvidenceTypeEnum {

    ;

    /** 业务类型码 */
    private final int code;

    /** 展示名称 */
    private final String desc;

    EvidenceTypeEnum(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 按码解析枚举
     *
     * @param code 业务类型码
     * @return 对应枚举; 空码或无匹配返回 null
     */
    public static EvidenceTypeEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (EvidenceTypeEnum type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        return null;
    }
}
