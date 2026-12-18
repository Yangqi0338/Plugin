package com.newzkl.platform.plugin.activity.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciActivityMonthUserBillRepository;
import com.newzkl.platform.plugin.activity.infrastructure.dao.CciActivityMonthUserBillDAO;
import com.newzkl.platform.plugin.activity.infrastructure.entity.CciActivityMonthUserBillDO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityMonthUserBillDTO;
import com.newzkl.platform.plugin.activity.model.query.CciBillUserQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

/**
 * CCI 活动月账单个人结算仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class CciActivityMonthUserBillRepositoryImpl extends RepositorySupport implements CciActivityMonthUserBillRepository {

    private final CciActivityMonthUserBillDAO cciActivityMonthUserBillDAO;

    @Override
    public List<CciActivityMonthUserBillDTO> listByBillMonth(String billMonth) {
        List<CciActivityMonthUserBillDO> entityList = cciActivityMonthUserBillDAO.selectList(cciActivityMonthUserBillDAO.getLw(billMonth));
        return TransferUtils.transfers(entityList, CciActivityMonthUserBillDTO.class);
    }

    @Override
    public CciActivityMonthUserBillDTO byBillMonthAndAccountId(String billMonth, Long accountId) {
        return TransferUtils.transfer(cciActivityMonthUserBillDAO.selectOne(cciActivityMonthUserBillDAO.getLw(billMonth, accountId)), CciActivityMonthUserBillDTO.class);
    }

    @Override
    public int create(CciActivityMonthUserBillDTO dto) {
        CciActivityMonthUserBillDO entity = TransferUtils.transfer(dto, CciActivityMonthUserBillDO.class);
        cciActivityMonthUserBillDAO.insert(entity);
        return 1;
    }

    @Override
    public int updateStat(String billMonth, Long accountId, Money personalAmount, Money directAmount,
                          Money teamAmount, BigDecimal teamRatio, Money preSettleCci) {
        // 仅覆盖统计列, actualSettleCci 与入账状态不动 (任务重跑不碰已发资金痕迹);
        // 已入账 (ENTERED, 资金已发) 行整行冻结不随任务重算漂移, 更新 0 行即冻结生效
        LambdaUpdateWrapper<CciActivityMonthUserBillDO> wrapper = new LambdaUpdateWrapper<CciActivityMonthUserBillDO>()
                .eq(CciActivityMonthUserBillDO::getBillMonth, billMonth)
                .eq(CciActivityMonthUserBillDO::getAccountId, accountId)
                .and(w -> w.isNull(CciActivityMonthUserBillDO::getEntryState)
                        .or().ne(CciActivityMonthUserBillDO::getEntryState, CciActivityEnum.CommissionState.ENTERED))
                .set(CciActivityMonthUserBillDO::getPersonalAmount, personalAmount)
                .set(CciActivityMonthUserBillDO::getDirectAmount, directAmount)
                .set(CciActivityMonthUserBillDO::getTeamAmount, teamAmount)
                .set(CciActivityMonthUserBillDO::getTeamRatio, teamRatio)
                .set(CciActivityMonthUserBillDO::getPreSettleCci, preSettleCci);
        return cciActivityMonthUserBillDAO.update(null, wrapper);
    }

    @Override
    public int fillSettle(String billMonth, Long accountId, Money actualSettleCci) {
        // 回填实际结算CCI并置待入账 (重试重写同值幂等, 已入账行由调用方跳过不重置)
        LambdaUpdateWrapper<CciActivityMonthUserBillDO> wrapper = new LambdaUpdateWrapper<CciActivityMonthUserBillDO>()
                .eq(CciActivityMonthUserBillDO::getBillMonth, billMonth)
                .eq(CciActivityMonthUserBillDO::getAccountId, accountId)
                .set(CciActivityMonthUserBillDO::getActualSettleCci, actualSettleCci)
                .set(CciActivityMonthUserBillDO::getEntryState, CciActivityEnum.CommissionState.WAIT_ENTRY);
        return cciActivityMonthUserBillDAO.update(null, wrapper);
    }

    @Override
    public int markEntered(String billMonth, Long accountId) {
        LambdaUpdateWrapper<CciActivityMonthUserBillDO> wrapper = new LambdaUpdateWrapper<CciActivityMonthUserBillDO>()
                .eq(CciActivityMonthUserBillDO::getBillMonth, billMonth)
                .eq(CciActivityMonthUserBillDO::getAccountId, accountId)
                .set(CciActivityMonthUserBillDO::getEntryState, CciActivityEnum.CommissionState.ENTERED);
        return cciActivityMonthUserBillDAO.update(null, wrapper);
    }

    @Override
    public Page<CciActivityMonthUserBillDTO> pageUser(CciBillUserQuery query) {
        Page<CciActivityMonthUserBillDO> page = cciActivityMonthUserBillDAO.selectPage(RepositorySupport.page(query), cciActivityMonthUserBillDAO.getLw(query));
        return TransferUtils.transferPage(page, CciActivityMonthUserBillDTO.class);
    }
}
