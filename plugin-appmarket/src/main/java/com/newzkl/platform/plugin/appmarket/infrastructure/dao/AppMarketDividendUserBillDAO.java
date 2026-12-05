package com.newzkl.platform.plugin.appmarket.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketDividendUserBillDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 应用市场分红人员明细 DAO
 *
 * @author noah
 */
@Mapper
@Repository
public interface AppMarketDividendUserBillDAO extends BaseMapper<AppMarketDividendUserBillDO> {
}
