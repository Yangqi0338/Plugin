package com.newzkl.platform.plugin.bi.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.bi.infrastructure.entity.display.BiStoreDisplayStrategyDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 门店展示配置指标策略 DAO
 */
@Mapper
public interface BiStoreDisplayStrategyDAO extends BaseMapper<BiStoreDisplayStrategyDO> {

    /**
     * 构建全量查询条件(按排序号升序)
     */
    default BaseLambdaQueryWrapper<BiStoreDisplayStrategyDO> getLw() {
        BaseLambdaQueryWrapper<BiStoreDisplayStrategyDO> wrapper = new BaseLambdaQueryWrapper<>(BiStoreDisplayStrategyDO.class);
        wrapper.orderByAsc(BiStoreDisplayStrategyDO::getSort);
        return wrapper;
    }
}
