package com.newzkl.platform.plugin.bi.infrastructure.entity.channel;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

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

    /** 订单金额(元)
     * @ext 支付成功时 +amount; 日表全量累计 = 总订单金额
     */
    private BigDecimal orderAmount;

    /** 订单数
     * @ext 支付成功时 +1; 日表全量累计 = 总订单数
     */
    private Integer orderCount;

    /** 支付金额(元)
     * @ext 支付时 +amount
     */
    private BigDecimal payAmount;

    /** 收益(元)
     * @ext 收益发生时 +amount
     */
    private BigDecimal income;

    /** 采购金余额(元)
     * @ext 余额变动时 ±diff 累加, 查询 SUM 得当前余额
     */
    private BigDecimal purchaseBalance;

    /** 商品席位
     * @ext 占用变动时 ±diff 累加, 查询 SUM 得当前占用
     */
    private Integer seatTotal;
}