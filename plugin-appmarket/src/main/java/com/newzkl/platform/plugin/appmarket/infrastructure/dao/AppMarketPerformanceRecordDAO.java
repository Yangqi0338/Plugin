package com.newzkl.platform.plugin.appmarket.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketPerformanceRecordDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 应用市场业绩记录 DAO
 *
 * @author noah
 */
@Mapper
@Repository
public interface AppMarketPerformanceRecordDAO extends BaseMapper<AppMarketPerformanceRecordDO> {
}
