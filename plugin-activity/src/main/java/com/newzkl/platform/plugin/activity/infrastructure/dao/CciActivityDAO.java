package com.newzkl.platform.plugin.activity.infrastructure.dao;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.activity.infrastructure.entity.CciActivityDO;
import com.newzkl.platform.plugin.activity.model.query.CciActivityQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * CCI 分销活动 DAO
 *
 * @author noah
 */
@Mapper
public interface CciActivityDAO extends BaseMapper<CciActivityDO> {

    /**
     * 构建活动查询条件
     *
     * @param req 活动查询
     * @return 查询条件包装
     */
    default BaseLambdaQueryWrapper<CciActivityDO> getLw(CciActivityQuery req) {
        BaseLambdaQueryWrapper<CciActivityDO> wrapper = new BaseLambdaQueryWrapper<>(CciActivityDO.class);
        wrapper.eq(req.getId() != null, CciActivityDO::getId, req.getId());
        wrapper.eq(StrUtil.isNotBlank(req.getActivityNo()), CciActivityDO::getActivityNo, req.getActivityNo());
        wrapper.like(StrUtil.isNotBlank(req.getName()), CciActivityDO::getName, req.getName());
        wrapper.eq(req.getState() != null, CciActivityDO::getState, req.getState());
        wrapper.eq(req.getType() != null, CciActivityDO::getType, req.getType());
        wrapper.eq(req.getSettleNode() != null, CciActivityDO::getSettleNode, req.getSettleNode());
        wrapper.ge(req.getStartTimeBegin() != null, CciActivityDO::getStartTime, req.getStartTimeBegin());
        wrapper.le(req.getStartTimeEnd() != null, CciActivityDO::getStartTime, req.getStartTimeEnd());
        wrapper.orderByDesc(CciActivityDO::getId);
        wrapper.orderBy(req);
        return wrapper;
    }
}
