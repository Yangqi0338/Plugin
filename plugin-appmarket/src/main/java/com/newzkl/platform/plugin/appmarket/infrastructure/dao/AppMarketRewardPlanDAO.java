package com.newzkl.platform.plugin.appmarket.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketRewardPlanDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 应用市场奖励发放计划 DAO
 *
 * @author noah
 */
@Mapper
@Repository
public interface AppMarketRewardPlanDAO extends BaseMapper<AppMarketRewardPlanDO> {
}
