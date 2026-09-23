package com.newzkl.platform.plugin.bi.model.req.supplier;

import lombok.Data;

/**
 * 供应商供货结算趋势查询请求
 *
 * <p>区间为闭区间整天, 只接受 {@code yyyy-MM-dd}(如 {@code 2026-03-01}); 两端都可空 ——
 * 缺省 {@code startTime} = 近 12 个自然月的月初、{@code endTime} = 今天。缺省装配在应用层完成
 * (domain 只认边界), 主体隔离仍由应用层注入当前登录供应商账号, 不接受请求传入</p>
 */
@Data
public class SupplierSettleTrendReq {

    /** 开始日期(含), yyyy-MM-dd; 空 = 近 12 个自然月的月初
     */
    private String startTime;

    /** 结束日期(含), yyyy-MM-dd; 空 = 今天
     */
    private String endTime;
}