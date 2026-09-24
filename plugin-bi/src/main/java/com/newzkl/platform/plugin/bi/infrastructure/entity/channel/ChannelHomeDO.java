package com.newzkl.platform.plugin.bi.infrastructure.entity.channel;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 渠道商 HOME 总览宽表
 *
 * <p>度量字段均为单值(事件落库时按增量/快照写入), 今/昨/累计由查询表域区分:
 * 实时表 = 今天, 日表按 biz_date = 昨天/历史累计</p>
 *
 * <p>实时表 dws_realtime_channel_home, 日表 dws_day_channel_home</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.CHANNEL)
public class ChannelHomeDO extends BIBaseDO {

    /** 订单金额
     * @ext 支付成功时 +amount; 日表全量累计 = 总订单金额(即支付金额); 落库 BIGINT(分)
     */
    private Money orderAmount;

    /** 订单数
     * @ext 支付成功时 +1; 日表全量累计 = 总订单数
     */
    private Integer orderCount;

    /** 收益
     * @ext 收益发生时 +amount; 落库 BIGINT(分)
     */
    private Money income;
}