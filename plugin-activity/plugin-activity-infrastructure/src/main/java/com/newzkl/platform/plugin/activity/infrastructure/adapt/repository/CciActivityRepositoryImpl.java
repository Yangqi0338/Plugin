package com.newzkl.platform.plugin.activity.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciActivityRepository;
import com.newzkl.platform.plugin.activity.infrastructure.dao.CciActivityDAO;
import com.newzkl.platform.plugin.activity.infrastructure.entity.CciActivityDO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityDTO;
import com.newzkl.platform.plugin.activity.model.query.CciActivityQuery;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * CCI 分销活动仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class CciActivityRepositoryImpl extends RepositorySupport implements CciActivityRepository {

    private final CciActivityDAO cciActivityDAO;

    @Override
    public Long create(CciActivityDTO dto) {
        CciActivityDO entity = TransferUtils.transfer(dto, CciActivityDO::new);
        ThrowsException.isTrue(cciActivityDAO.insert(entity) != 1, BaseErrorCode.CUSTOM, "新建CCI分销活动失败");
        return entity.getId();
    }

    @Override
    public int update(CciActivityDTO dto) {
        ThrowsException.isTrue(dto.getId() == null, BaseErrorCode.PARAM, "编辑CCI分销活动缺少活动ID");
        CciActivityDO entity = TransferUtils.transfer(dto, CciActivityDO::new);
        return cciActivityDAO.updateById(entity);
    }

    @Override
    public CciActivityDTO detail(Long id) {
        CciActivityDO entity = cciActivityDAO.selectById(id);
        return TransferUtils.transfer(entity, CciActivityDTO::new);
    }

    @Override
    public CciActivityDTO detailByNo(String activityNo) {
        CciActivityQuery query = new CciActivityQuery();
        query.setActivityNo(activityNo);
        query.resetQuerySingle();
        CciActivityDO entity = cciActivityDAO.selectOne(cciActivityDAO.getLw(query));
        return TransferUtils.transfer(entity, CciActivityDTO::new);
    }

    @Override
    public Page<CciActivityDTO> page(CciActivityQuery query) {
        Page<CciActivityDO> page = cciActivityDAO.selectPage(RepositorySupport.page(query), cciActivityDAO.getLw(query));
        return TransferUtils.transferPage(page, CciActivityDTO.class);
    }

    @Override
    public List<CciActivityDTO> listByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        List<CciActivityDO> entityList = cciActivityDAO.selectBatchIds(ids);
        return TransferUtils.transfers(entityList, CciActivityDTO.class);
    }

    @Override
    public int updateState(Long id, CciActivityEnum.State state) {
        CciActivityDO entity = new CciActivityDO();
        entity.setId(id);
        entity.setState(state);
        return cciActivityDAO.updateById(entity);
    }

    @Override
    public int startDueActivities(LocalDateTime now) {
        LambdaUpdateWrapper<CciActivityDO> wrapper = new LambdaUpdateWrapper<CciActivityDO>()
                .eq(CciActivityDO::getState, CciActivityEnum.State.NOT_START)
                .le(CciActivityDO::getStartTime, now)
                .set(CciActivityDO::getState, CciActivityEnum.State.RUNNING);
        return cciActivityDAO.update(null, wrapper);
    }

    @Override
    public int endExpiredActivities(LocalDateTime now) {
        LambdaUpdateWrapper<CciActivityDO> wrapper = new LambdaUpdateWrapper<CciActivityDO>()
                .in(CciActivityDO::getState, CciActivityEnum.State.NOT_START, CciActivityEnum.State.RUNNING)
                .lt(CciActivityDO::getEndTime, now)
                .set(CciActivityDO::getState, CciActivityEnum.State.ENDED);
        return cciActivityDAO.update(null, wrapper);
    }
}
