package com.newzkl.platform.plugin.bi.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.bi.infrastructure.entity.home.BiBlockchainHomePageBlockConfigDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 知链数据展示策略块配置 DAO
 */
@Mapper
public interface BiBlockchainHomePageBlockConfigDAO extends BaseMapper<BiBlockchainHomePageBlockConfigDO> {

    /**
     * 构建按块查询条件(block 为 null 查全量)
     */
    default BaseLambdaQueryWrapper<BiBlockchainHomePageBlockConfigDO> getLw(String block) {
        BaseLambdaQueryWrapper<BiBlockchainHomePageBlockConfigDO> wrapper = new BaseLambdaQueryWrapper<>(BiBlockchainHomePageBlockConfigDO.class);
        if (block != null) {
            wrapper.eq(BiBlockchainHomePageBlockConfigDO::getBlock, block);
        }
        return wrapper;
    }
}
