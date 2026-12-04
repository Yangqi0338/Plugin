package com.newzkl.platform.plugin.activity.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciCommissionRecordRepository;
import com.newzkl.platform.plugin.activity.infrastructure.dao.CciCommissionRecordDAO;
import com.newzkl.platform.plugin.activity.infrastructure.entity.CciCommissionRecordDO;
import com.newzkl.platform.plugin.activity.model.dto.CciCommissionEnteredSumDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciCommissionRecordDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;

/**
 * CCI 分佣记录仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class CciCommissionRecordRepositoryImpl extends RepositorySupport implements CciCommissionRecordRepository {

    private final CciCommissionRecordDAO cciCommissionRecordDAO;

    @Override
    public int batchCreate(List<CciCommissionRecordDTO> list) {
        if (list == null || list.isEmpty()) {
            return 0;
        }
        List<CciCommissionRecordDO> entityList = TransferUtils.transfers(list, CciCommissionRecordDO.class);
        // 逐条 insert 走事务绑定的 SqlSession: MP insert(Collection) 批量方法在独立 BATCH session 执行,
        // 不会清当前事务 SqlSession 的一级缓存, 落库后同参重查会命中插入前的缓存空列表
        entityList.forEach(cciCommissionRecordDAO::insert);
        return entityList.size();
    }

    @Override
    public List<CciCommissionRecordDTO> listByOrderNo(String orderNo) {
        LambdaQueryWrapper<CciCommissionRecordDO> wrapper = new LambdaQueryWrapper<CciCommissionRecordDO>()
                .eq(CciCommissionRecordDO::getOrderNo, orderNo)
                .orderByAsc(CciCommissionRecordDO::getGeneration);
        List<CciCommissionRecordDO> entityList = cciCommissionRecordDAO.selectList(wrapper);
        return TransferUtils.transfers(entityList, CciCommissionRecordDTO.class);
    }

    @Override
    public int updateState(List<Long> ids, CciActivityEnum.CommissionState state) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        LambdaUpdateWrapper<CciCommissionRecordDO> wrapper = new LambdaUpdateWrapper<CciCommissionRecordDO>()
                .in(CciCommissionRecordDO::getId, ids)
                .set(CciCommissionRecordDO::getState, state);
        return cciCommissionRecordDAO.update(null, wrapper);
    }

    @Override
    public Money sumPendingCommissionBalance(Long accountId) {
        return cciCommissionRecordDAO.sumPendingCommissionBalance(accountId);
    }

    @Override
    public Money sumPendingCommissionCci(Long accountId) {
        return cciCommissionRecordDAO.sumPendingCommissionCci(accountId);
    }

    @Override
    public List<CciCommissionEnteredSumDTO> listEnteredCommissionBalance(List<Long> accountIds) {
        if (accountIds == null || accountIds.isEmpty()) {
            return Collections.emptyList();
        }
        return cciCommissionRecordDAO.listEnteredCommissionBalance(accountIds);
    }

    @Override
    public List<CciCommissionEnteredSumDTO> listEnteredCommissionCci(List<Long> accountIds) {
        if (accountIds == null || accountIds.isEmpty()) {
            return Collections.emptyList();
        }
        return cciCommissionRecordDAO.listEnteredCommissionCci(accountIds);
    }
}
