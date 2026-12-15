package com.newzkl.platform.plugin.bi.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 数字底座主体类型枚举
 *
 * <p>供主体统计宽表(participant_type 字段)与消费端分流使用,
 * 主体计数口径: 注册/创建成功即 +1, 只加不减</p>
 */
@Getter
@AllArgsConstructor
public enum BiParticipantType {

    /** 供应商 */
    SUPPLIER(1),
    /** 数字中台账号(平台管理员/平台员工) */
    ADMIN_ACCOUNT(2),
    /** MMT 账号(脉脉通渠道商) */
    MMT_ACCOUNT(3),
    /** 数字门店 */
    STORE(4);

    /** 宽表存储码 */
    private final Integer code;

    /**
     * 按存储码反查
     *
     * @param code 宽表存储码
     * @return 主体类型, 无匹配返回 null
     */
    public static BiParticipantType getByCode(Integer code) {
        for (BiParticipantType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return null;
    }
}
