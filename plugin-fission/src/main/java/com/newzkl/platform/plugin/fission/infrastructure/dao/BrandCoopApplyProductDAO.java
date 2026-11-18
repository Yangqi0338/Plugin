package com.newzkl.platform.plugin.fission.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.fission.infrastructure.entity.BrandCoopApplyProductDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 品牌共建申请产品资料 DAO
 *
 * @author noah
 */
@Mapper
@Repository
public interface BrandCoopApplyProductDAO extends BaseMapper<BrandCoopApplyProductDO> {

    /**
     * 按申请单查产品资料列表
     *
     * @param applyId 申请单主键
     * @return 产品资料列表, 无则空列表
     */
    default List<BrandCoopApplyProductDO> selectByApplyId(Long applyId) {
        return this.selectList(new BaseLambdaQueryWrapper<BrandCoopApplyProductDO>()
                .eq(BrandCoopApplyProductDO::getApplyId, applyId)
                .orderByAsc(BrandCoopApplyProductDO::getId));
    }
}
