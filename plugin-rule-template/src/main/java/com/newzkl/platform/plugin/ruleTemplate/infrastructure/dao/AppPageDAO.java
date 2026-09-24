package com.newzkl.platform.plugin.ruleTemplate.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity.AppPageDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 小程序页面路由表Mapper接口
 *
 * @author KC
 */
@Mapper
public interface AppPageDAO extends BaseMapper<AppPageDO> {
}
