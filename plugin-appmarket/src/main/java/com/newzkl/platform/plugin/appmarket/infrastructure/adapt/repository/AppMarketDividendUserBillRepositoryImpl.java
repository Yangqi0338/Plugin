package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketDividendUserBillRepository;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketDividendUserBillDAO;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketDividendUserBillDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketDividendUserBillDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketDividendUserBillQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 应用市场分红人员明细仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class AppMarketDividendUserBillRepositoryImpl extends RepositorySupport
        implements AppMarketDividendUserBillRepository {

    private final AppMarketDividendUserBillDAO appMarketDividendUserBillDAO;

    /**
     * 查询账单下全部人员明细
     *
     * @param billId 账单ID
     * @return 人员明细列表, 无则空列表
     */
    @Override
    public List<AppMarketDividendUserBillDTO> listByBillId(Long billId) {
        List<AppMarketDividendUserBillDO> rows = appMarketDividendUserBillDAO.selectList(
                new LambdaQueryWrapper<AppMarketDividendUserBillDO>()
                        .eq(AppMarketDividendUserBillDO::getBillId, billId)
                        .orderByAsc(AppMarketDividendUserBillDO::getId));
        return TransferUtils.transfers(rows, AppMarketDividendUserBillDTO.class);
    }

    /**
     * 删除账单下全部人员明细
     *
     * @param billId 账单ID
     * @return 删除行数
     */
    @Override
    public int deleteByBillId(Long billId) {
        return appMarketDividendUserBillDAO.delete(new LambdaQueryWrapper<AppMarketDividendUserBillDO>()
                .eq(AppMarketDividendUserBillDO::getBillId, billId));
    }

    /**
     * 批量新增人员明细
     *
     * @param userBills 人员明细列表
     * @return 插入行数
     */
    @Override
    public int saveBatch(List<AppMarketDividendUserBillDTO> userBills) {
        int count = 0;
        for (AppMarketDividendUserBillDTO userBill : userBills) {
            count += appMarketDividendUserBillDAO.insert(
                    TransferUtils.transfer(userBill, AppMarketDividendUserBillDO.class));
        }
        return count;
    }

    /**
     * 人员明细分页
     *
     * @param query 查询条件
     * @return 人员明细分页
     */
    @Override
    public Page<AppMarketDividendUserBillDTO> pageByBillId(AppMarketDividendUserBillQuery query) {
        Page<AppMarketDividendUserBillDO> page = appMarketDividendUserBillDAO.selectPage(
                RepositorySupport.page(query), new LambdaQueryWrapper<AppMarketDividendUserBillDO>()
                        .eq(AppMarketDividendUserBillDO::getBillId, query.getBillId())
                        .orderByDesc(AppMarketDividendUserBillDO::getId));
        return TransferUtils.transferPage(page, AppMarketDividendUserBillDTO.class);
    }

    /**
     * 回填人员实际结算金额
     *
     * @param id 人员明细ID
     * @param amount 实际结算金额
     * @return 影响行数
     */
    @Override
    public int updateActualAmount(Long id, Money amount) {
        return appMarketDividendUserBillDAO.update(null, new LambdaUpdateWrapper<AppMarketDividendUserBillDO>()
                .eq(AppMarketDividendUserBillDO::getId, id)
                .set(AppMarketDividendUserBillDO::getActualSettleAmount, amount));
    }

    /**
     * 条件置为已发放
     *
     * @param id 人员明细ID
     * @param issuedTime 实际发放时间
     * @return 本次推进成功返回 true, 已发放返回 false
     */
    @Override
    public boolean markIssued(Long id, LocalDateTime issuedTime) {
        int updated = appMarketDividendUserBillDAO.update(null, new LambdaUpdateWrapper<AppMarketDividendUserBillDO>()
                .eq(AppMarketDividendUserBillDO::getId, id)
                .eq(AppMarketDividendUserBillDO::getStatus, AppMarketEnum.PlanStatus.PENDING_ISSUE)
                .set(AppMarketDividendUserBillDO::getStatus, AppMarketEnum.PlanStatus.ISSUED)
                .set(AppMarketDividendUserBillDO::getIssuedTime, issuedTime));
        return updated > 0;
    }

    /**
     * 回写 CCI 换算结果
     *
     * @param id 人员明细ID
     * @param quantity 换算数量
     * @param unitPrice 换算单价
     * @return 影响行数
     */
    @Override
    public int updateCciResult(Long id, Money quantity, BigDecimal unitPrice) {
        return appMarketDividendUserBillDAO.update(null, new LambdaUpdateWrapper<AppMarketDividendUserBillDO>()
                .eq(AppMarketDividendUserBillDO::getId, id)
                .set(AppMarketDividendUserBillDO::getCciQuantity, quantity)
                .set(AppMarketDividendUserBillDO::getCciUnitPrice, unitPrice));
    }
}
