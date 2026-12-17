package com.newzkl.platform.plugin.bi.infrastructure.dao.dataset;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.bi.infrastructure.entity.dataset.DatasetDynamicDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 数据集动态快照数据访问
 */
@Mapper
public interface DatasetDynamicDAO extends BaseMapper<DatasetDynamicDO> {
}
