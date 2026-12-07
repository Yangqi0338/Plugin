package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppRepository;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketAppDAO;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketAppDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketAppQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * 应用市场应用仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class AppMarketAppRepositoryImpl extends RepositorySupport implements AppMarketAppRepository {

    private final AppMarketAppDAO appMarketAppDAO;

    @Override
    public AppMarketAppDTO get(Long id) {
        return TransferUtils.transfer(appMarketAppDAO.selectById(id), AppMarketAppDTO.class);
    }

    @Override
    public List<AppMarketAppDTO> listByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return TransferUtils.transfers(appMarketAppDAO.selectByIds(ids), AppMarketAppDTO.class);
    }

    @Override
    public Long save(AppMarketAppDTO app) {
        AppMarketAppDO appDO = TransferUtils.transfer(app, AppMarketAppDO.class);
        appMarketAppDAO.insert(appDO);
        return appDO.getId();
    }

    @Override
    public int update(AppMarketAppDTO app) {
        AppMarketAppDO appDO = TransferUtils.transfer(app, AppMarketAppDO.class);
        appDO.preUpdate();
        return appMarketAppDAO.updateById(appDO);
    }

    @Override
    public Page<AppMarketAppDTO> page(AppMarketAppQuery query) {
        Page<AppMarketAppDO> page = appMarketAppDAO.selectPage(RepositorySupport.page(query),
                appMarketAppDAO.getLw(query));
        return TransferUtils.transferPage(page, AppMarketAppDTO.class);
    }

    @Override
    public boolean existsByAppType(AppMarketEnum.AppType appType) {
        Long count = appMarketAppDAO.selectCount(new LambdaQueryWrapper<AppMarketAppDO>()
                .eq(AppMarketAppDO::getAppType, appType));
        return count != null && count > 0;
    }

    /**
     * 查询指定时点生效的模板应用
     *
     * @param at 判定时点
     * @return 模板应用列表, 无则空列表
     */
    @Override
    public List<AppMarketAppDTO> listEffectiveTemplates(java.time.LocalDateTime at) {
        List<AppMarketAppDO> rows = appMarketAppDAO.selectList(new LambdaQueryWrapper<AppMarketAppDO>()
                .eq(AppMarketAppDO::getAppType, AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE)
                .eq(AppMarketAppDO::getStatus, com.newzkl.platform.base.common.core.model.enums.CommonEnum.YesOrNo.YES)
                .le(AppMarketAppDO::getEffectiveTime, at));
        return TransferUtils.transfers(rows, AppMarketAppDTO.class);
    }

    /**
     * 查询当前生效且启用的应用
     *
     * @param appType 应用类型, 可空
     * @param appId 应用ID, 可空
     * @return 应用列表, 无则空列表
     */
    @Override
    public List<AppMarketAppDTO> listEffectiveApps(AppMarketEnum.AppType appType, Long appId) {
        List<AppMarketAppDO> rows = appMarketAppDAO.selectList(new LambdaQueryWrapper<AppMarketAppDO>()
                .eq(AppMarketAppDO::getStatus, CommonEnum.YesOrNo.YES)
                .le(AppMarketAppDO::getEffectiveTime, LocalDateTime.now())
                .eq(appType != null, AppMarketAppDO::getAppType, appType)
                .eq(appId != null, AppMarketAppDO::getId, appId)
                .orderByAsc(AppMarketAppDO::getId));
        return TransferUtils.transfers(rows, AppMarketAppDTO.class);
    }
}
