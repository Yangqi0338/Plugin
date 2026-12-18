package com.newzkl.platform.plugin.bi.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.bi.infrastructure.entity.display.BiStoreDisplayPaceDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 门店展示配置累加节奏 DAO
 */
@Mapper
public interface BiStoreDisplayPaceDAO extends BaseMapper<BiStoreDisplayPaceDO> {

    /**
     * 构建单行查询条件
     */
    default BaseLambdaQueryWrapper<BiStoreDisplayPaceDO> getLw() {
        return new BaseLambdaQueryWrapper<>(BiStoreDisplayPaceDO.class);
    }
}
