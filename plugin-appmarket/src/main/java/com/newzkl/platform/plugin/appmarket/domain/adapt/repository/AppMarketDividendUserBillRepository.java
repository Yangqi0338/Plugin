package com.newzkl.platform.plugin.appmarket.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketDividendUserBillDTO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketDividendUserBillQuery;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 应用市场分红人员明细仓储
 *
 * @author noah
 */
public interface AppMarketDividendUserBillRepository {

    /**
     * 查询账单下全部人员明细
     *
     * @param billId 账单ID
     * @return 人员明细列表, 无则空列表
     */
    List<AppMarketDividendUserBillDTO> listByBillId(Long billId);

    /**
     * 删除账单下全部人员明细
     *
     * @param billId 账单ID
     * @return 删除行数
     */
    int deleteByBillId(Long billId);

    /**
     * 批量新增人员明细
     *
     * @param userBills 人员明细列表
     * @return 插入行数
     */
    int saveBatch(List<AppMarketDividendUserBillDTO> userBills);

    /**
     * 人员明细分页
     *
     * @param query 查询条件
     * @return 人员明细分页
     */
    Page<AppMarketDividendUserBillDTO> pageByBillId(AppMarketDividendUserBillQuery query);

    /**
     * 回填人员实际结算金额
     *
     * @param id 人员明细ID
     * @param amount 实际结算金额
     * @return 影响行数
     */
    int updateActualAmount(Long id, Money amount);

    /**
     * 条件置为已发放
     *
     * @param id 人员明细ID
     * @param issuedTime 实际发放时间
     * @return 本次推进成功返回 true, 已发放返回 false
     */
    boolean markIssued(Long id, LocalDateTime issuedTime);

    /**
     * 回写 CCI 换算结果
     *
     * @param id 人员明细ID
     * @param quantity 换算数量
     * @param unitPrice 换算单价
     * @return 影响行数
     */
    int updateCciResult(Long id, Money quantity, BigDecimal unitPrice);
}
