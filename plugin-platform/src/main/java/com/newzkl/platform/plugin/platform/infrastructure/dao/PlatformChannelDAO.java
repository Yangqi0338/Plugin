package com.newzkl.platform.plugin.platform.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformChannelDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 渠道商 (总平台视角) DAO
 *
 * @author KC
 */
@Mapper
public interface PlatformChannelDAO extends BaseMapper<PlatformChannelDO> {

    /**
     * 按租户 ID 查询关联渠道商
     */
    @Select("SELECT * FROM channel WHERE tenant_id = #{tenantId} AND del_flag = 0 LIMIT 1")
    PlatformChannelDO selectByTenantId(@Param("tenantId") Long tenantId);
}
