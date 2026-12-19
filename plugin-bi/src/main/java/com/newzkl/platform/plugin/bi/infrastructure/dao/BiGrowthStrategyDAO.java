package com.newzkl.platform.plugin.bi.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.bi.infrastructure.entity.growth.BiGrowthStrategyDO;
import com.newzkl.platform.plugin.bi.model.enums.GrowthSceneEnum;
import org.apache.ibatis.annotations.Mapper;

/**
 * BI 演示数据增长策略项 DAO
 *
 * @author noah
 */
@Mapper
public interface BiGrowthStrategyDAO extends BaseMapper<BiGrowthStrategyDO> {

    /**
     * 构建按场景查询条件(按排序号升序, scene 为 null 查全场景)
     */
    default BaseLambdaQueryWrapper<BiGrowthStrategyDO> getLw(GrowthSceneEnum scene) {
        BaseLambdaQueryWrapper<BiGrowthStrategyDO> wrapper = new BaseLambdaQueryWrapper<>(BiGrowthStrategyDO.class);
        if (scene != null) {
            wrapper.eq(BiGrowthStrategyDO::getScene, scene);
        }
        wrapper.orderByAsc(BiGrowthStrategyDO::getSort);
        return wrapper;
    }
}
