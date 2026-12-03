package com.newzkl.platform.plugin.appmarket.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketAppGoodsDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 应用商品关系 DAO
 *
 * @author noah
 */
@Mapper
@Repository
public interface AppMarketAppGoodsDAO extends BaseMapper<AppMarketAppGoodsDO> {
}
