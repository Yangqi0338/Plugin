package com.newzkl.platform.plugin.fission.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 供应链金融产品类型枚举
 *
 * <p>供应商可发起预申请的金融产品类型, 单选值按 IEnum code 落整型列</p>
 *
 * @author noah
 */
@Getter
@AllArgsConstructor
public enum ScfFinanceTypeEnum implements IEnum<Integer> {
    /** 垫资代采 */
    ADVANCE_PURCHASE(1, "垫资代采"),
    /** 应收账款融资 */
    RECEIVABLE_FINANCING(2, "应收账款融资"),
    ;
    @EnumValue
    @JsonValue
    private final Integer code;
    private final String value;
}
