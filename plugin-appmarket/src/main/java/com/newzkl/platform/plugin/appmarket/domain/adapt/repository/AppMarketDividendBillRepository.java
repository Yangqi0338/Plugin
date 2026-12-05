package com.newzkl.platform.plugin.appmarket.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketDividendBillDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketDividendBillQuery;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 应用市场分红账单仓储
 *
 * @author noah
 */
public interface AppMarketDividendBillRepository {

    /**
     * 按应用类型与结算周期查询账单
     *
     * @param appType 应用类型
     * @param billMonth 结算周期
     * @return 账单, 不存在返回 null
     */
    AppMarketDividendBillDTO byAppTypeAndMonth(AppMarketEnum.AppType appType, String billMonth);

    /**
     * 按主键查询账单
     *
     * @param id 账单ID
     * @return 账单, 不存在返回 null
     */
    AppMarketDividendBillDTO get(Long id);

    /**
     * 新增账单
     *
     * @param bill 账单
     * @return 新记录主键
     */
    Long save(AppMarketDividendBillDTO bill);

    /**
     * 更新账单
     *
     * @param bill 账单
     * @return 影响行数
     */
    int update(AppMarketDividendBillDTO bill);

    /**
     * 账单分页
     *
     * @param query 查询条件
     * @return 账单分页, 按周期倒序
     */
    Page<AppMarketDividendBillDTO> page(AppMarketDividendBillQuery query);

    /**
     * 条件回填调整营收并置已调整
     *
     * @param id 账单ID
     * @param adjustedRevenue 调整后项目月营收
     * @param actualSettleDividend 调整后分红池
     * @return 本次更新成功返回 true, 已结算返回 false
     */
    boolean markAdjusted(Long id, Money adjustedRevenue, Money actualSettleDividend);

    /**
     * 首次结算发起时落结算时间
     *
     * @param id 账单ID
     * @param settleTime 结算发起时间
     * @return 影响行数
     */
    int markSettleTimeIfAbsent(Long id, LocalDateTime settleTime);

    /**
     * 条件置为已结算发放
     *
     * @param id 账单ID
     * @param actualSettleDividend 实际结算分红池
     * @param settleTime 结算时间
     * @return 本次推进成功返回 true, 已结算返回 false
     */
    boolean markSettled(Long id, Money actualSettleDividend, LocalDateTime settleTime);

    /**
     * 查询已发起结算但未完成的账单
     *
     * @param limit 最大返回条数
     * @return 待续发账单列表, 按结算发起时间升序
     */
    List<AppMarketDividendBillDTO> listSettleResume(int limit);
}
