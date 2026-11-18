package com.newzkl.platform.plugin.fission.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.fission.infrastructure.entity.ScfFinanceQuotaDO;
import com.newzkl.platform.plugin.fission.model.enums.ScfFinanceTypeEnum;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 供应链金融授信额度 DAO
 *
 * @author noah
 */
@Mapper
@Repository
public interface ScfFinanceQuotaDAO extends BaseMapper<ScfFinanceQuotaDO> {

    /**
     * 按账号与产品类型查额度
     *
     * @param accountId   供应商账号ID
     * @param financeType 金融产品类型
     * @return 额度记录, 无则 null
     */
    default ScfFinanceQuotaDO selectByType(Long accountId, ScfFinanceTypeEnum financeType) {
        return this.selectOne(new BaseLambdaQueryWrapper<ScfFinanceQuotaDO>()
                .eq(ScfFinanceQuotaDO::getAccountId, accountId)
                .eq(ScfFinanceQuotaDO::getFinanceType, financeType));
    }

    /**
     * 按账号查全部类型额度
     *
     * @param accountId 供应商账号ID
     * @return 额度记录列表, 无则空列表
     */
    default List<ScfFinanceQuotaDO> selectByAccountId(Long accountId) {
        return this.selectList(new BaseLambdaQueryWrapper<ScfFinanceQuotaDO>()
                .eq(ScfFinanceQuotaDO::getAccountId, accountId));
    }
}
