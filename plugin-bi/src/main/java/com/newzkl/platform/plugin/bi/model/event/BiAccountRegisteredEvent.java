package com.newzkl.platform.plugin.bi.model.event;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 账号注册事件(BI 独立负载类, 字段与生产端 {@code AccountRegisteredEvent} 同名按名反序列化)
 *
 * <p>消费端固定写 admin 端宽表, 按 {@code identity} 分流: 会员计入 OverviewDO/MemberSummaryDO/MonthSummaryDO 的
 * 「新增会员」, 商户类身份计入 MonthSummaryDO 的「本月新入驻」。归属主体 = {@code accountId}(新账号id)。</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiAccountRegisteredEvent implements Serializable {

    /** 新账号id(归属主体) */
    private Long accountId;

    /** 注册身份(会员/供应商/渠道商/服务商/脉脉通渠道商, 消费端据此分流) */
    private AccountEnum.Identity identity;

    /** 业务真实发生时间(账号注册时刻, 由生产方携带) */
    private LocalDateTime occurredAt;
}