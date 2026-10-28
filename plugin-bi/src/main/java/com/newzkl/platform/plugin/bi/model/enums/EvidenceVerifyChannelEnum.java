package com.newzkl.platform.plugin.bi.model.enums;

import lombok.Getter;

/**
 * 核验渠道
 *
 * <p>码值为 BI 侧初稿, 与写入侧接入时对齐。</p>
 */
@Getter
public enum EvidenceVerifyChannelEnum {

    CONSUMER_SCAN(1, "消费者扫码"),

    SUPPLIER_VERIFY(2, "供应商核验"),

    API_CALL(3, "API接口调用"),

    REGULATOR_AUDIT(4, "监管/审计通道");

    /** 渠道码 */
    private final int code;

    /** 展示名称 */
    private final String desc;

    EvidenceVerifyChannelEnum(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 按码解析枚举
     *
     * @param code 渠道码
     * @return 对应枚举; 空码或无匹配返回 null
     */
    public static EvidenceVerifyChannelEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (EvidenceVerifyChannelEnum channel : values()) {
            if (channel.code == code) {
                return channel;
            }
        }
        return null;
    }
}
