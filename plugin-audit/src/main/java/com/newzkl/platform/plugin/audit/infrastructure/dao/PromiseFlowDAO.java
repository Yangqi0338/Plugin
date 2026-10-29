package com.newzkl.platform.plugin.audit.infrastructure.dao;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.audit.infrastructure.entity.PromiseFlowDO;
import com.newzkl.platform.plugin.audit.model.query.PromiseFlowQuery;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

import java.util.List;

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
     * <p>{@code pendingOnly=true} 为待缴页签: 只看「待缴未提交(CUSTOM) + 被拒待重提(FAIL)」两类,
     * 与单值/多值审核态条件互斥优先 (先按页签收敛, 再叠加其他条件)</p>
     *
     * @param query 查询条件
     * @return lambda 查询包装器
     */
    default BaseLambdaQueryWrapper<PromiseFlowDO> getLw(PromiseFlowQuery query) {
        BaseLambdaQueryWrapper<PromiseFlowDO> lw = new BaseLambdaQueryWrapper<PromiseFlowDO>()
                .notEmptyIn(PromiseFlowDO::getId, query.getIdList())
                .notEmptyEq(PromiseFlowDO::getAccountId, query.getAccountId())
                .notEmptyEq(PromiseFlowDO::getAuditState, query.getAuditState())
                .notEmptyIn(PromiseFlowDO::getAuditState, query.getAuditStateList())
                .betweenDate(PromiseFlowDO::getCreateTime, query.getCreateTime());
        // 待缴页签: CUSTOM(待缴未提交) + FAIL(被拒待重提) 两类, 不写本类链式返回 (in 返回 MP LambdaQueryWrapper)
        if (Boolean.TRUE.equals(query.getPendingOnly())) {
            lw.in(PromiseFlowDO::getAuditState, List.of(AuditEnum.State.CUSTOM, AuditEnum.State.FAIL));
        }
        lw.orderBy(query);
        return lw;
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

    /**
     * 按账号查可复用的流水行 (CUSTOM 待缴 或 FAIL 被拒后待重提)
     *
     * <p>9307 裁决: 被拒后再次提交复用同一行, 不再 insert 新行。取最近一条 CUSTOM/FAIL 单,
     * 已通过/待审核不复用 (limit 1 兜底脏数据)。</p>
     *
     * @param accountId 账号ID
     * @return 可复用流水单, 无则 null
     */
    default PromiseFlowDO reusableFlow(Long accountId) {
        return this.selectOne(new BaseLambdaQueryWrapper<PromiseFlowDO>()
                .eq(PromiseFlowDO::getAccountId, accountId)
                .in(PromiseFlowDO::getAuditState, List.of(AuditEnum.State.CUSTOM, AuditEnum.State.FAIL))
                .orderByDesc(PromiseFlowDO::getId)
                .last("limit 1"));
    }

    /**
     * 按账号查最新一条流水 (含拒绝原因, 供应商端展示用)
     *
     * @param accountId 账号ID
     * @return 最新流水单, 无则 null
     */
    default PromiseFlowDO latestFlow(Long accountId) {
        return this.selectOne(new BaseLambdaQueryWrapper<PromiseFlowDO>()
                .eq(PromiseFlowDO::getAccountId, accountId)
                .orderByDesc(PromiseFlowDO::getId)
                .last("limit 1"));
    }

    /**
     * 复用同一行重新提交: 更新金额/保证金类型/支付方式/凭证/审核态, 并清空历史拒绝原因
     *
     * <p>分两步: 先 {@code updateById} 落非空字段 (走 DO 字段类型处理器, 金额/枚举与既有写入路径一致);
     * 再用显式 UPDATE 把拒绝原因置 null —— {@code updateById} 忽略 null, 拒绝原因清不掉。
     * 凭证为空时一并清空, 避免残留上一次的凭证图。</p>
     *
     * @param flow 待更新流水 (id 必填)
     * @return 影响行数 (主更新)
     */
    default int resubmit(PromiseFlowDO flow) {
        int rows = this.updateById(flow);
        this.update(null, new LambdaUpdateWrapper<PromiseFlowDO>()
                .eq(PromiseFlowDO::getId, flow.getId())
                .set(PromiseFlowDO::getAuditRefuseReason, null)
                .set(PromiseFlowDO::getCertificateUrl, flow.getCertificateUrl()));
        return rows;
    }
}
