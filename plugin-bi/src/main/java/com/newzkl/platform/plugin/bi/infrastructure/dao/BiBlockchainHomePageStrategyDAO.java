package com.newzkl.platform.plugin.bi.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.bi.infrastructure.entity.home.BiBlockchainHomePageStrategyDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 知链数据展示策略项 DAO
 */
@Mapper
public interface BiBlockchainHomePageStrategyDAO extends BaseMapper<BiBlockchainHomePageStrategyDO> {

    /**
     * 构建全量查询条件(按排序号升序)
     */
    default BaseLambdaQueryWrapper<BiBlockchainHomePageStrategyDO> getLw() {
        BaseLambdaQueryWrapper<BiBlockchainHomePageStrategyDO> wrapper = new BaseLambdaQueryWrapper<>(BiBlockchainHomePageStrategyDO.class);
        wrapper.orderByAsc(BiBlockchainHomePageStrategyDO::getSort);
        return wrapper;
    }
}
