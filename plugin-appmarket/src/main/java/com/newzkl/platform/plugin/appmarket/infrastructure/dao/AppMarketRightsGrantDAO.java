package com.newzkl.platform.plugin.appmarket.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketRightsGrantDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 权益发放台账 DAO
 *
 * @author noah
 */
@Mapper
@Repository
public interface AppMarketRightsGrantDAO extends BaseMapper<AppMarketRightsGrantDO> {
}
