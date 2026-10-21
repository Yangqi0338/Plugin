package com.newzkl.platform.plugin.audit.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.audit.infrastructure.entity.PromiseFlowDO;
import com.newzkl.platform.plugin.audit.model.query.PromiseFlowQuery;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 保证金流水 DAO
 *
 * @author KC
 */
@Mapper
@Repository
public interface PromiseFlowDAO extends BaseMapper<PromiseFlowDO> {

    /**
     * 构建保证金流水查询条件
     *
     * @param query 查询条件
     * @return lambda 查询包装器
     */
    default BaseLambdaQueryWrapper<PromiseFlowDO> getLw(PromiseFlowQuery query) {
        return new BaseLambdaQueryWrapper<PromiseFlowDO>()
                .notEmptyIn(PromiseFlowDO::getId, query.getIdList())
                .notEmptyEq(PromiseFlowDO::getAccountId, query.getAccountId())
                .notEmptyEq(PromiseFlowDO::getAuditState, query.getAuditState())
                .notEmptyIn(PromiseFlowDO::getAuditState, query.getAuditStateList())
                .betweenDate(PromiseFlowDO::getCreateTime, query.getCreateTime())
                ;
    }

    /**
     * 按账号查未提交的待缴流水单
     *
     * <p>审核通过时由平台预建: {@code auditState=CUSTOM}、无支付方式/凭证。
     * 同账号正常至多一条, 历史脏数据兜底按主键倒序取最新一条 (限 1 行, 避免 selectOne 多行报错)。</p>
     *
     * @param accountId 账号ID
     * @return 待缴流水单, 无则 null
     */
    default PromiseFlowDO pendingFlow(Long accountId) {
        return this.selectOne(new BaseLambdaQueryWrapper<PromiseFlowDO>()
                .eq(PromiseFlowDO::getAccountId, accountId)
                .eq(PromiseFlowDO::getAuditState, AuditEnum.State.CUSTOM)
                .orderByDesc(PromiseFlowDO::getId)
                .last("limit 1"));
    }
}
