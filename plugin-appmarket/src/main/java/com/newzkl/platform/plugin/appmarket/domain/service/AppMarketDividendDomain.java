package com.newzkl.platform.plugin.appmarket.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketDividendBillDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketDividendBillQuery;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketDividendUserBillQuery;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketDividendUserBillRes;

/**
 * 应用市场月度分红领域服务
 *
 * <p>按应用类型与结算周期生成预结算账单; 公式按结算时快照的分红条件分派</p>
 *
 * @author noah
 */
public interface AppMarketDividendDomain {

    /**
     * 生成指定应用类型与结算周期的预结算账单
     *
     * <p>只生成预结算单, 不触发结算发放; 已结算 / 已发起结算的账单跳过,
     * 结算发起后不重建, 避免已换算数量与账单金额脱钩</p>
     *
     * @param appType 应用类型
     * @param billMonth 结算周期 (yyyy-MM)
     */
    void generate(AppMarketEnum.AppType appType, String billMonth);

    /**
     * 人工结算并按 CCI 一次性发放
     *
     * <p>结算周期须早于当前月; 结算时携带调整后营收, 未携带按统计营收 (已发起结算时按已记录营收);
     * 按账单快照比例与人员权重重算实际金额, 参与人与业绩不变; 逐人换算入账, 失败人员保持待发放,
     * 重试续跑; 全部完成后账单置已结算发放</p>
     *
     * @param billId 账单ID
     * @param adjustedRevenue 调整后项目月营收, 未调整传 null
     */
    void settle(Long billId, Money adjustedRevenue);

    /**
     * 分红账单分页
     *
     * @param query 查询条件
     * @return 账单分页, 按周期倒序
     */
    Page<AppMarketDividendBillDTO> pageBills(AppMarketDividendBillQuery query);

    /**
     * 分红人员明细分页
     *
     * @param query 查询条件
     * @return 人员明细分页, 含账号昵称与头像
     */
    Page<AppMarketDividendUserBillRes> pageUsers(AppMarketDividendUserBillQuery query);
}
