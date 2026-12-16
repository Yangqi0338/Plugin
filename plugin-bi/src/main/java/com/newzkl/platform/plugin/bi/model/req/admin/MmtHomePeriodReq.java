package com.newzkl.platform.plugin.bi.model.req.admin;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.plugin.bi.model.enums.MmtHomePeriod;
import lombok.Data;

import java.io.Serializable;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * MMT 首页周期请求
 */
@Data
public class MmtHomePeriodReq implements Serializable {

    /**
     * 统计周期
     *
     * @ext 缺省今日，支持 TODAY / LAST_7_DAYS / LAST_30_DAYS
     */
    private String period = MmtHomePeriod.TODAY.name();

    /** 请求中夹带的未知字段 */
    @JsonIgnore
    private final Set<String> unknownFields = new LinkedHashSet<>();

    /**
     * 收集未声明字段，用于拒绝额外的主体范围参数
     *
     * @param name 字段名
     * @param value 字段值
     */
    @JsonAnySetter
    public void collectUnknownField(String name, Object value) {
        unknownFields.add(name);
    }

    /**
     * 校验请求仅包含周期
     */
    public void validate() {
        ThrowsException.isTrue(!unknownFields.isEmpty(), BaseErrorCode.PARAM,
                "不支持的参数: " + String.join(",", unknownFields));
    }

    /**
     * 解析有效周期
     *
     * @return 统计周期，空值按今日处理
     */
    public MmtHomePeriod resolvePeriod() {
        return MmtHomePeriod.from(period);
    }
}
