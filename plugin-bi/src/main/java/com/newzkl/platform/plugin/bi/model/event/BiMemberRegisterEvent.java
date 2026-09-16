package com.newzkl.platform.plugin.bi.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 会员注册事件(BI 独立负载类, 字段与生产端 {@code MemberRegisterEvent} 同名按名反序列化)
 *
 * <p>消费端固定写 admin 端宽表(OverviewDO/MemberSummaryDO 的「新增会员」「会员总数」+1)。
 * 归属主体 = {@code memberId}(新账号id)。</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiMemberRegisterEvent implements Serializable {

    /** 新账号id(=会员id, 归属主体) */
    private Long memberId;

    /** 业务真实发生时间(会员注册时刻, 由生产方携带) */
    private LocalDateTime occurredAt;
}