package com.newzkl.platform.plugin.bi.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.bi.infrastructure.entity.home.BiWorkbenchStatConfigDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 工作台统计卡片演示配置 DAO
 */
@Mapper
public interface BiWorkbenchStatConfigDAO extends BaseMapper<BiWorkbenchStatConfigDO> {

    /**
     * 构建全量查询条件(按排序号升序)
     */
    default BaseLambdaQueryWrapper<BiWorkbenchStatConfigDO> getLw() {
        BaseLambdaQueryWrapper<BiWorkbenchStatConfigDO> wrapper = new BaseLambdaQueryWrapper<>(BiWorkbenchStatConfigDO.class);
        wrapper.orderByAsc(BiWorkbenchStatConfigDO::getSort);
        return wrapper;
    }
}
