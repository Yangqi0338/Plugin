package com.newzkl.platform.plugin.blockchain.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 证书类型 (数字权益证书申请类型)
 *
 * @author noah
 */
@Getter
@AllArgsConstructor
public enum CertificateType implements IEnum<Integer> {
    /**
     * 数字门店持有权
     */
    STORE_OWNERSHIP(1, "数字门店持有权"),
    /**
     * 数据资源持有权
     */
    DATA_RESOURCE_OWNERSHIP(2, "数据资源持有权"),
    ;
    @EnumValue
    @JsonValue
    private final Integer code;
    private final String value;

    /**
     * 按码值取枚举实例
     *
     * @param code 码值
     * @return 枚举实例, 未命中返回 null
     */
    public static CertificateType getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (CertificateType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return null;
    }
}
