package com.newzkl.platform.plugin.appmarket.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketDividendBillDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 应用市场分红账单 DAO
 *
 * @author noah
 */
@Mapper
@Repository
public interface AppMarketDividendBillDAO extends BaseMapper<AppMarketDividendBillDO> {
}
