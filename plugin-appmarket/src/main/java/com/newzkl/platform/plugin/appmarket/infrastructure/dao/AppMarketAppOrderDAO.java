package com.newzkl.platform.plugin.appmarket.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketAppOrderDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 应用订单 DAO
 *
 * @author noah
 */
@Mapper
@Repository
public interface AppMarketAppOrderDAO extends BaseMapper<AppMarketAppOrderDO> {
}
