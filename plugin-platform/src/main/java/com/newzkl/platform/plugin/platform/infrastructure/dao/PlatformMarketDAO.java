package com.newzkl.platform.plugin.platform.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformMarketDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 市场 (自营平台侧) DAO
 *
 * @author KC
 */
@Mapper
public interface PlatformMarketDAO extends BaseMapper<PlatformMarketDO> {

    /**
     * 按租户 ID 查询专属市场
     *
     * @param tenantId 租户 ID
     * @return 专属市场，不存在返回 null
     */
    default PlatformMarketDO selectExclusiveByTenantId(Long tenantId) {
        if (tenantId == null) {
            return null;
        }
        return selectOne(Wrappers.<PlatformMarketDO>lambdaQuery()
                .eq(PlatformMarketDO::getTenantId, tenantId)
                .eq(PlatformMarketDO::getMarketType, MarketEnum.MarketTypeEnum.EXCLUSIVE)
                .last("LIMIT 1"));
    }
}
