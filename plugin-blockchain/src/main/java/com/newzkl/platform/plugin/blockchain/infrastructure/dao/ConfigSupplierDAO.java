package com.newzkl.platform.plugin.blockchain.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.ConfigSupplierDO;
import com.newzkl.platform.plugin.blockchain.model.query.ConfigSupplierQuery;
import org.apache.ibatis.annotations.Mapper;

/**
 * ConfigSupplierDAO继承基类
 */
@Mapper
public interface ConfigSupplierDAO extends BaseMapper<ConfigSupplierDO> {

    /**
     * 构建供应商配置查询条件
     *
     * <p>supplierId 为 null 时不拼该条件(全表); 调用方保证供应商维度查询必传</p>
     *
     * @param query 查询条件
     * @return 查询条件包装, 恒非 null
     */
    default BaseLambdaQueryWrapper<ConfigSupplierDO> getLw(ConfigSupplierQuery query) {
        BaseLambdaQueryWrapper<ConfigSupplierDO> wrapper = new BaseLambdaQueryWrapper<>(ConfigSupplierDO.class);
        if (query != null && query.getSupplierId() != null) {
            wrapper.eq(ConfigSupplierDO::getSupplierId, query.getSupplierId());
        }
        wrapper.orderBy(query);
        return wrapper;
    }
}
