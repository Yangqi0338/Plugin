package com.newzkl.platform.plugin.notification.dynamic.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.notification.dynamic.infrastructure.entity.DynamicConfigDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;

/**
 * 动态类型开关配置 DAO
 *
 * @author noah
 */
@Mapper
@Repository
public interface DynamicConfigDAO extends BaseMapper<DynamicConfigDO> {

    /**
     * 构造查询条件
     *
     * @param typeCodes 类型编码集合, 可空
     * @param enabled   是否启用, 可空
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<DynamicConfigDO> getLw(Collection<String> typeCodes, Boolean enabled) {
        BaseLambdaQueryWrapper<DynamicConfigDO> lw = new BaseLambdaQueryWrapper<>();
        lw.notEmptyIn(DynamicConfigDO::getTypeCode, typeCodes)
                .eq(enabled != null, DynamicConfigDO::getEnabled, enabled)
                .orderByAsc(DynamicConfigDO::getTypeCode);
        return lw;
    }

    /**
     * 按类型编码查配置行
     *
     * @param typeCode 类型编码
     * @return 配置行, 未命中返回 null
     */
    default DynamicConfigDO getByTypeCode(String typeCode) {
        return selectOne(getLw(List.of(typeCode), null));
    }
}
