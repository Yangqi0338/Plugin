package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppGoodsRepository;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketAppGoodsDAO;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketAppGoodsDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppGoodsDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;

/**
 * 应用商品关系仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class AppMarketAppGoodsRepositoryImpl extends RepositorySupport implements AppMarketAppGoodsRepository {

    private final AppMarketAppGoodsDAO appMarketAppGoodsDAO;

    @Override
    public List<AppMarketAppGoodsDTO> listByAppId(Long appId) {
        LambdaQueryWrapper<AppMarketAppGoodsDO> wrapper = new LambdaQueryWrapper<AppMarketAppGoodsDO>()
                .eq(AppMarketAppGoodsDO::getAppId, appId)
                .orderByAsc(AppMarketAppGoodsDO::getId);
        return TransferUtils.transfers(appMarketAppGoodsDAO.selectList(wrapper), AppMarketAppGoodsDTO.class);
    }

    @Override
    public List<AppMarketAppGoodsDTO> listByAppIds(List<Long> appIds) {
        if (appIds == null || appIds.isEmpty()) {
            return Collections.emptyList();
        }
        LambdaQueryWrapper<AppMarketAppGoodsDO> wrapper = new LambdaQueryWrapper<AppMarketAppGoodsDO>()
                .in(AppMarketAppGoodsDO::getAppId, appIds)
                .orderByAsc(AppMarketAppGoodsDO::getId);
        return TransferUtils.transfers(appMarketAppGoodsDAO.selectList(wrapper), AppMarketAppGoodsDTO.class);
    }

    /**
     * 按应用ID集批量查询商品关系 (受限行数)
     *
     * @param appIds 应用ID集
     * @param limit 最大行数
     * @return 商品关系列表, 无则空列表
     */
    @Override
    public List<AppMarketAppGoodsDTO> listByAppIds(List<Long> appIds, int limit) {
        if (appIds == null || appIds.isEmpty() || limit <= 0) {
            return Collections.emptyList();
        }
        LambdaQueryWrapper<AppMarketAppGoodsDO> wrapper = new LambdaQueryWrapper<AppMarketAppGoodsDO>()
                .in(AppMarketAppGoodsDO::getAppId, appIds)
                .orderByAsc(AppMarketAppGoodsDO::getId)
                .last("LIMIT " + limit);
        return TransferUtils.transfers(appMarketAppGoodsDAO.selectList(wrapper), AppMarketAppGoodsDTO.class);
    }

    @Override
    public int deleteByAppId(Long appId) {
        LambdaQueryWrapper<AppMarketAppGoodsDO> wrapper = new LambdaQueryWrapper<AppMarketAppGoodsDO>()
                .eq(AppMarketAppGoodsDO::getAppId, appId);
        return appMarketAppGoodsDAO.delete(wrapper);
    }

    @Override
    public int batchSave(List<AppMarketAppGoodsDTO> list) {
        if (list == null || list.isEmpty()) {
            return 0;
        }
        List<AppMarketAppGoodsDO> rows = TransferUtils.transfers(list, AppMarketAppGoodsDO.class);
        appMarketAppGoodsDAO.insert(rows);
        return rows.size();
    }
}
