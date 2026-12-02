package com.newzkl.platform.plugin.appmarket.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketTypeConfigDO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 应用类型基础配置 DAO
 *
 * @author noah
 */
@Mapper
@Repository
public interface AppMarketTypeConfigDAO extends BaseMapper<AppMarketTypeConfigDO> {

    /**
     * 按应用类型查询基础配置
     *
     * @param appType 应用类型
     * @return 基础配置, 未配置返回 null
     */
    default AppMarketTypeConfigDO selectByAppType(AppMarketEnum.AppType appType) {
        return selectOne(new BaseLambdaQueryWrapper<AppMarketTypeConfigDO>()
                .eq(AppMarketTypeConfigDO::getAppType, appType));
    }
}
