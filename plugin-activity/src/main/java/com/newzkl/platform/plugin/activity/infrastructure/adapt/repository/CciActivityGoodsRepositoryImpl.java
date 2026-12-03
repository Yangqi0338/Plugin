package com.newzkl.platform.plugin.activity.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciActivityGoodsRepository;
import com.newzkl.platform.plugin.activity.infrastructure.dao.CciActivityGoodsDAO;
import com.newzkl.platform.plugin.activity.infrastructure.entity.CciActivityGoodsDO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityGoodsDTO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * CCI 分销活动商品仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class CciActivityGoodsRepositoryImpl extends RepositorySupport implements CciActivityGoodsRepository {

    private final CciActivityGoodsDAO cciActivityGoodsDAO;

    @Override
    public List<CciActivityGoodsDTO> listValidByActivityId(Long activityId) {
        LambdaQueryWrapper<CciActivityGoodsDO> wrapper = new LambdaQueryWrapper<CciActivityGoodsDO>()
                .eq(CciActivityGoodsDO::getActivityId, activityId)
                .eq(CciActivityGoodsDO::getState, CommonEnum.YesOrNo.YES)
                .eq(CciActivityGoodsDO::getValidFlag, CciActivityEnum.GoodsFlag.NORMAL)
                .orderByAsc(CciActivityGoodsDO::getId);
        List<CciActivityGoodsDO> entityList = cciActivityGoodsDAO.selectList(wrapper);
        return TransferUtils.transfers(entityList, CciActivityGoodsDTO.class);
    }

    @Override
    public List<CciActivityGoodsDTO> listValidByGoodsIds(List<Long> goodsIds) {
        if (goodsIds == null || goodsIds.isEmpty()) {
            return Collections.emptyList();
        }
        LambdaQueryWrapper<CciActivityGoodsDO> wrapper = new LambdaQueryWrapper<CciActivityGoodsDO>()
                .in(CciActivityGoodsDO::getGoodsId, goodsIds)
                .eq(CciActivityGoodsDO::getState, CommonEnum.YesOrNo.YES)
                .eq(CciActivityGoodsDO::getValidFlag, CciActivityEnum.GoodsFlag.NORMAL)
                .orderByAsc(CciActivityGoodsDO::getId);
        List<CciActivityGoodsDO> entityList = cciActivityGoodsDAO.selectList(wrapper);
        return TransferUtils.transfers(entityList, CciActivityGoodsDTO.class);
    }

    @Override
    public int batchCreate(List<CciActivityGoodsDTO> list) {
        if (list == null || list.isEmpty()) {
            return 0;
        }
        List<CciActivityGoodsDO> entityList = TransferUtils.transfers(list, CciActivityGoodsDO.class);
        // 逐条 insert 走事务绑定的 SqlSession: MP insert(Collection) 批量方法在独立 BATCH session 执行,
        // 不会清当前事务 SqlSession 的一级缓存, 落库后同参重查会命中插入前的缓存空列表
        entityList.forEach(cciActivityGoodsDAO::insert);
        return entityList.size();
    }

    @Override
    public int deleteByActivityId(Long activityId) {
        LambdaQueryWrapper<CciActivityGoodsDO> wrapper = new LambdaQueryWrapper<CciActivityGoodsDO>()
                .eq(CciActivityGoodsDO::getActivityId, activityId);
        return cciActivityGoodsDAO.delete(wrapper);
    }

    @Override
    public long countValidByActivityId(Long activityId) {
        LambdaQueryWrapper<CciActivityGoodsDO> wrapper = new LambdaQueryWrapper<CciActivityGoodsDO>()
                .eq(CciActivityGoodsDO::getActivityId, activityId)
                .eq(CciActivityGoodsDO::getState, CommonEnum.YesOrNo.YES)
                .eq(CciActivityGoodsDO::getValidFlag, CciActivityEnum.GoodsFlag.NORMAL);
        return cciActivityGoodsDAO.selectCount(wrapper);
    }

    @Override
    public List<CciActivityGoodsDTO> listValidBySpuIdsExcludeActivity(List<Long> spuIds, Long excludeActivityId) {
        if (spuIds == null || spuIds.isEmpty()) {
            return Collections.emptyList();
        }
        LambdaQueryWrapper<CciActivityGoodsDO> wrapper = new LambdaQueryWrapper<CciActivityGoodsDO>()
                .in(CciActivityGoodsDO::getSpuId, spuIds)
                .eq(CciActivityGoodsDO::getState, CommonEnum.YesOrNo.YES);
        if (excludeActivityId != null) {
            wrapper.ne(CciActivityGoodsDO::getActivityId, excludeActivityId);
        }
        List<CciActivityGoodsDO> entityList = cciActivityGoodsDAO.selectList(wrapper);
        return TransferUtils.transfers(entityList, CciActivityGoodsDTO.class);
    }

    @Override
    public List<Long> listActivityIdsBySpuIds(List<Long> spuIds) {
        if (spuIds == null || spuIds.isEmpty()) {
            return Collections.emptyList();
        }
        LambdaQueryWrapper<CciActivityGoodsDO> wrapper = new LambdaQueryWrapper<CciActivityGoodsDO>()
                .in(CciActivityGoodsDO::getSpuId, spuIds)
                .select(CciActivityGoodsDO::getActivityId);
        return cciActivityGoodsDAO.selectList(wrapper).stream()
                .map(CciActivityGoodsDO::getActivityId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    @Override
    public int updateValidFlagBySpuIds(List<Long> spuIds, CciActivityEnum.GoodsFlag flag) {
        if (spuIds == null || spuIds.isEmpty() || flag == null) {
            return 0;
        }
        LambdaUpdateWrapper<CciActivityGoodsDO> wrapper = new LambdaUpdateWrapper<CciActivityGoodsDO>()
                .in(CciActivityGoodsDO::getSpuId, spuIds)
                .set(CciActivityGoodsDO::getValidFlag, flag);
        return cciActivityGoodsDAO.update(null, wrapper);
    }
}
