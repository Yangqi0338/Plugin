package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketActivityRepository;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketActivityDAO;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketActivityDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketActivityDTO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketActivityQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 应用活动仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class AppMarketActivityRepositoryImpl extends RepositorySupport implements AppMarketActivityRepository {

    private final AppMarketActivityDAO appMarketActivityDAO;

    @Override
    public AppMarketActivityDTO get(Long id) {
        return TransferUtils.transfer(appMarketActivityDAO.selectById(id), AppMarketActivityDTO.class);
    }

    @Override
    public Long save(AppMarketActivityDTO activity) {
        AppMarketActivityDO activityDO = TransferUtils.transfer(activity, AppMarketActivityDO.class);
        appMarketActivityDAO.insert(activityDO);
        return activityDO.getId();
    }

    @Override
    public int update(AppMarketActivityDTO activity) {
        return appMarketActivityDAO.updateById(TransferUtils.transfer(activity, AppMarketActivityDO.class));
    }

    @Override
    public Page<AppMarketActivityDTO> page(AppMarketActivityQuery query) {
        Page<AppMarketActivityDO> page = appMarketActivityDAO.selectPage(RepositorySupport.page(query),
                appMarketActivityDAO.getLw(query));
        return TransferUtils.transferPage(page, AppMarketActivityDTO.class);
    }
}
