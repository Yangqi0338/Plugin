package com.newzkl.platform.plugin.platform.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * SPU (总平台视角) DAO
 *
 * @author KC
 */
@Mapper
public interface PlatformSpuDAO extends BaseMapper<PlatformSpuDO> {
}
