package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketDividendBillRepository;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketDividendBillDAO;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketDividendBillDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketDividendBillDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketDividendBillQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 应用市场分红账单仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class AppMarketDividendBillRepositoryImpl extends RepositorySupport implements AppMarketDividendBillRepository {

    private final AppMarketDividendBillDAO appMarketDividendBillDAO;

    /**
     * 按应用类型与结算周期查询账单
     *
     * @param appType 应用类型
     * @param billMonth 结算周期
     * @return 账单, 不存在返回 null
     */
    @Override
    public AppMarketDividendBillDTO byAppTypeAndMonth(AppMarketEnum.AppType appType, String billMonth) {
        AppMarketDividendBillDO bill = appMarketDividendBillDAO.selectOne(
                new LambdaQueryWrapper<AppMarketDividendBillDO>()
                        .eq(AppMarketDividendBillDO::getAppType, appType)
                        .eq(AppMarketDividendBillDO::getBillMonth, billMonth));
        return TransferUtils.transfer(bill, AppMarketDividendBillDTO.class);
    }

    /**
     * 按主键查询账单
     *
     * @param id 账单ID
     * @return 账单, 不存在返回 null
     */
    @Override
    public AppMarketDividendBillDTO get(Long id) {
        return TransferUtils.transfer(appMarketDividendBillDAO.selectById(id), AppMarketDividendBillDTO.class);
    }

    /**
     * 新增账单
     *
     * @param bill 账单
     * @return 新记录主键
     */
    @Override
    public Long save(AppMarketDividendBillDTO bill) {
        AppMarketDividendBillDO billDO = TransferUtils.transfer(bill, AppMarketDividendBillDO.class);
        appMarketDividendBillDAO.insert(billDO);
        return billDO.getId();
    }

    /**
     * 更新账单
     *
     * @param bill 账单
     * @return 影响行数
     */
    @Override
    public int update(AppMarketDividendBillDTO bill) {
        return appMarketDividendBillDAO.updateById(TransferUtils.transfer(bill, AppMarketDividendBillDO.class));
    }

    /**
     * 账单分页
     *
     * @param query 查询条件
     * @return 账单分页, 按周期倒序
     */
    @Override
    public Page<AppMarketDividendBillDTO> page(AppMarketDividendBillQuery query) {
        LambdaQueryWrapper<AppMarketDividendBillDO> wrapper = new LambdaQueryWrapper<AppMarketDividendBillDO>()
                .eq(query.getAppType() != null, AppMarketDividendBillDO::getAppType, query.getAppType())
                .eq(query.getBillMonth() != null && !query.getBillMonth().isBlank(),
                        AppMarketDividendBillDO::getBillMonth, query.getBillMonth())
                .eq(query.getState() != null, AppMarketDividendBillDO::getState, query.getState())
                .orderByDesc(AppMarketDividendBillDO::getBillMonth)
                .orderByDesc(AppMarketDividendBillDO::getId);
        Page<AppMarketDividendBillDO> page = appMarketDividendBillDAO.selectPage(RepositorySupport.page(query), wrapper);
        return TransferUtils.transferPage(page, AppMarketDividendBillDTO.class);
    }

    /**
     * 条件回填调整营收并置已调整
     *
     * @param id 账单ID
     * @param adjustedRevenue 调整后项目月营收
     * @param actualSettleDividend 调整后分红池
     * @return 本次更新成功返回 true, 已结算返回 false
     */
    @Override
    public boolean markAdjusted(Long id, Money adjustedRevenue, Money actualSettleDividend) {
        int updated = appMarketDividendBillDAO.update(null, new LambdaUpdateWrapper<AppMarketDividendBillDO>()
                .eq(AppMarketDividendBillDO::getId, id)
                .ne(AppMarketDividendBillDO::getState, AppMarketEnum.DividendBillState.SETTLED)
                .set(AppMarketDividendBillDO::getAdjustedRevenue, adjustedRevenue)
                .set(AppMarketDividendBillDO::getActualSettleDividend, actualSettleDividend)
                .set(AppMarketDividendBillDO::getState, AppMarketEnum.DividendBillState.ADJUSTED));
        return updated > 0;
    }

    /**
     * 首次结算发起时落结算时间
     *
     * @param id 账单ID
     * @param settleTime 结算发起时间
     * @return 影响行数
     */
    @Override
    public int markSettleTimeIfAbsent(Long id, LocalDateTime settleTime) {
        return appMarketDividendBillDAO.update(null, new LambdaUpdateWrapper<AppMarketDividendBillDO>()
                .eq(AppMarketDividendBillDO::getId, id)
                .ne(AppMarketDividendBillDO::getState, AppMarketEnum.DividendBillState.SETTLED)
                .isNull(AppMarketDividendBillDO::getSettleTime)
                .set(AppMarketDividendBillDO::getSettleTime, settleTime));
    }

    /**
     * 条件置为已结算发放
     *
     * @param id 账单ID
     * @param actualSettleDividend 实际结算分红池
     * @param settleTime 结算时间
     * @return 本次推进成功返回 true, 已结算返回 false
     */
    @Override
    public boolean markSettled(Long id, Money actualSettleDividend, LocalDateTime settleTime) {
        int updated = appMarketDividendBillDAO.update(null, new LambdaUpdateWrapper<AppMarketDividendBillDO>()
                .eq(AppMarketDividendBillDO::getId, id)
                .ne(AppMarketDividendBillDO::getState, AppMarketEnum.DividendBillState.SETTLED)
                .set(AppMarketDividendBillDO::getActualSettleDividend, actualSettleDividend)
                .set(AppMarketDividendBillDO::getState, AppMarketEnum.DividendBillState.SETTLED)
                .set(AppMarketDividendBillDO::getSettleTime, settleTime));
        return updated > 0;
    }

    /**
     * 查询已发起结算但未完成的账单
     *
     * @param limit 最大返回条数
     * @return 待续发账单列表, 按结算发起时间升序
     */
    @Override
    public List<AppMarketDividendBillDTO> listSettleResume(int limit) {
        List<AppMarketDividendBillDO> rows = appMarketDividendBillDAO.selectList(
                new LambdaQueryWrapper<AppMarketDividendBillDO>()
                        .isNotNull(AppMarketDividendBillDO::getSettleTime)
                        .ne(AppMarketDividendBillDO::getState, AppMarketEnum.DividendBillState.SETTLED)
                        .orderByAsc(AppMarketDividendBillDO::getSettleTime)
                        .orderByAsc(AppMarketDividendBillDO::getId)
                        .last("LIMIT " + limit));
        return TransferUtils.transfers(rows, AppMarketDividendBillDTO.class);
    }
}
