package com.newzkl.platform.plugin.blockchain.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 证书处理状态 (数字权益证书, 落 certificate.cert_state)
 *
 * <p>三态口径: 申请中覆盖「审核中 + 审核通过待上链 + 上链中」整个窗口, 上链成功才转已持有;
 * 待申请/待解锁为无记录派生态, 不落库 (由列表出参 displayState 表达)</p>
 *
 * @author noah
 */
@Getter
@AllArgsConstructor
public enum CertificateState implements IEnum<Integer> {
    /**
     * 申请中 (提交后, 含审核中与上链窗口)
     */
    APPLYING(1, "申请中"),
    /**
     * 已持有 (上链成功, 证书编号已回写)
     */
    OWNED(2, "已持有"),
    /**
     * 未通过 (审核驳回, 可重新办理)
     */
    REFUSED(3, "未通过"),
    ;
    @EnumValue
    @JsonValue
    private final Integer code;
    private final String value;
}
