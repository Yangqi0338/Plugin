package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketActivityGoodsRepository;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketActivityGoodsDAO;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketActivityGoodsDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketActivityGoodsDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;

/**
 * 应用活动商品关系仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class AppMarketActivityGoodsRepositoryImpl extends RepositorySupport implements AppMarketActivityGoodsRepository {

    private final AppMarketActivityGoodsDAO appMarketActivityGoodsDAO;

    @Override
    public List<Long> listGoodsIdsByActivityId(Long activityId) {
        LambdaQueryWrapper<AppMarketActivityGoodsDO> wrapper = new LambdaQueryWrapper<AppMarketActivityGoodsDO>()
                .eq(AppMarketActivityGoodsDO::getActivityId, activityId)
                .orderByAsc(AppMarketActivityGoodsDO::getId);
        return appMarketActivityGoodsDAO.selectList(wrapper).stream()
                .map(AppMarketActivityGoodsDO::getGoodsId)
                .toList();
    }

    @Override
    public List<AppMarketActivityGoodsDTO> listByActivityIds(List<Long> activityIds) {
        if (activityIds == null || activityIds.isEmpty()) {
            return Collections.emptyList();
        }
        LambdaQueryWrapper<AppMarketActivityGoodsDO> wrapper = new LambdaQueryWrapper<AppMarketActivityGoodsDO>()
                .in(AppMarketActivityGoodsDO::getActivityId, activityIds)
                .orderByAsc(AppMarketActivityGoodsDO::getId);
        return TransferUtils.transfers(appMarketActivityGoodsDAO.selectList(wrapper), AppMarketActivityGoodsDTO.class);
    }

    @Override
    public int deleteByActivityId(Long activityId) {
        LambdaQueryWrapper<AppMarketActivityGoodsDO> wrapper = new LambdaQueryWrapper<AppMarketActivityGoodsDO>()
                .eq(AppMarketActivityGoodsDO::getActivityId, activityId);
        return appMarketActivityGoodsDAO.delete(wrapper);
    }

    @Override
    public int batchSave(List<AppMarketActivityGoodsDTO> list) {
        if (list == null || list.isEmpty()) {
            return 0;
        }
        List<AppMarketActivityGoodsDO> rows = TransferUtils.transfers(list, AppMarketActivityGoodsDO.class);
        appMarketActivityGoodsDAO.insert(rows);
        return rows.size();
    }
}
