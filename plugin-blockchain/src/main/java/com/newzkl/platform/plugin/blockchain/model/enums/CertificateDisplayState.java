package com.newzkl.platform.plugin.blockchain.model.enums;

import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 证书展示状态 (我的证书列表出参, 后端按落库状态 + 依赖关系派生, 前端零推导)
 *
 * <p>待申请/待解锁不落库: 无证书记录时按证书类型依赖关系派生 (数据资源持有权
 * 需数字门店持有权已持有, 否则待解锁)</p>
 *
 * @author noah
 */
@Getter
@AllArgsConstructor
public enum CertificateDisplayState implements IEnum<Integer> {
    /**
     * 待申请 (无证书记录且当前可申请)
     */
    WAIT_APPLY(1, "待申请"),
    /**
     * 待解锁 (数据资源持有权且数字门店持有权未持有)
     */
    WAIT_UNLOCK(2, "待解锁"),
    /**
     * 申请中 (已提交, 覆盖审核与上链窗口)
     */
    APPLYING(3, "申请中"),
    /**
     * 已持有 (上链成功)
     */
    OWNED(4, "已持有"),
    /**
     * 未通过 (审核驳回)
     */
    REFUSED(5, "未通过"),
    ;
    @JsonValue
    private final Integer code;
    private final String value;
}
