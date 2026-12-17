package com.newzkl.platform.plugin.blockchain.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.CertificateDO;
import com.newzkl.platform.plugin.blockchain.model.query.CertificateQuery;
import org.apache.ibatis.annotations.Mapper;

/**
 * 证书 DAO
 *
 * @author noah
 */
@Mapper
public interface CertificateDAO extends BaseMapper<CertificateDO> {

    /**
     * 构建证书查询条件 (提交时间倒序; 筛选条件空参不拼)
     */
    default BaseLambdaQueryWrapper<CertificateDO> getLw(CertificateQuery query) {
        BaseLambdaQueryWrapper<CertificateDO> lw = new BaseLambdaQueryWrapper<CertificateDO>()
                .notNullEq(CertificateDO::getAccountId, query.getAccountId())
                .notNullEq(CertificateDO::getCertType, query.getCertType())
                .notNullEq(CertificateDO::getAuditState, query.getAuditState())
                .notEmptyLike(CertificateDO::getStoreName, query.getStoreName());
        lw.orderBy(query);
        return lw;
    }
}
