package com.newzkl.platform.plugin.appmarket.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketActivityGoodsDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 应用活动商品关系 DAO
 *
 * @author noah
 */
@Mapper
@Repository
public interface AppMarketActivityGoodsDAO extends BaseMapper<AppMarketActivityGoodsDO> {
}
