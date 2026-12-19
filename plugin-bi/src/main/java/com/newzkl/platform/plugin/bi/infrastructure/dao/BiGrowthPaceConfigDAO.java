package com.newzkl.platform.plugin.bi.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.bi.infrastructure.entity.growth.BiGrowthPaceConfigDO;
import com.newzkl.platform.plugin.bi.model.enums.GrowthSceneEnum;
import org.apache.ibatis.annotations.Mapper;

/**
 * BI 演示数据增长节奏配置 DAO
 *
 * @author noah
 */
@Mapper
public interface BiGrowthPaceConfigDAO extends BaseMapper<BiGrowthPaceConfigDO> {

    /**
     * 构建按场景+范围查询条件(scene/scope 为 null 查全量)
     */
    default BaseLambdaQueryWrapper<BiGrowthPaceConfigDO> getLw(GrowthSceneEnum scene, String scope) {
        BaseLambdaQueryWrapper<BiGrowthPaceConfigDO> wrapper = new BaseLambdaQueryWrapper<>(BiGrowthPaceConfigDO.class);
        if (scene != null) {
            wrapper.eq(BiGrowthPaceConfigDO::getScene, scene);
        }
        if (scope != null) {
            wrapper.eq(BiGrowthPaceConfigDO::getScope, scope);
        }
        return wrapper;
    }
}
