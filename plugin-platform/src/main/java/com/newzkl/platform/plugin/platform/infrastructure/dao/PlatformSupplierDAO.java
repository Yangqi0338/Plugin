package com.newzkl.platform.plugin.platform.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSupplierDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 总平台供应商
 *
 * @author KC
 */
@Mapper
public interface PlatformSupplierDAO extends BaseMapper<PlatformSupplierDO> {

    /** 通过签名渠道直接限定供应商，排除已删除的客户和供应商。 */
    @Select("""
            SELECT s.id FROM supplier s
            JOIN tenant t ON t.id = s.tenant_id AND t.del_flag = 0
            WHERE t.channel_id = #{channelId} AND s.del_flag = 0
            """)
    List<Long> selectIdsByChannelId(@Param("channelId") Long channelId);
}
