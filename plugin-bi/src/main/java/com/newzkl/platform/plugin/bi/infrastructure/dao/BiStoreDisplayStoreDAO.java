package com.newzkl.platform.plugin.bi.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.bi.infrastructure.entity.display.BiStoreDisplayStoreDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 门店展示配置选中门店 DAO
 */
@Mapper
public interface BiStoreDisplayStoreDAO extends BaseMapper<BiStoreDisplayStoreDO> {

    /**
     * 构建全量查询条件
     */
    default BaseLambdaQueryWrapper<BiStoreDisplayStoreDO> getLw() {
        return new BaseLambdaQueryWrapper<>(BiStoreDisplayStoreDO.class);
    }
}
