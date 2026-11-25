package com.newzkl.platform.plugin.fission.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.fission.model.dto.ScfFinanceApply;
import com.newzkl.platform.plugin.fission.model.dto.ScfFinanceQuota;
import com.newzkl.platform.plugin.fission.model.enums.ScfFinanceTypeEnum;
import com.newzkl.platform.plugin.fission.model.query.ScfFinanceApplyQuery;

/**
 * 供应链金融申请仓储
 *
 * <p>方法单一持久化动作铁律: 一次保存/一次编辑/一次分页查/一次单查各成方法</p>
 *
 * @author noah
 */
public interface ScfFinanceApplyRepository {

    /**
     * 保存供应链金融申请单
     *
     * @param apply 申请单
     * @return 申请单主键
     */
    Long applySave(ScfFinanceApply apply);

    /**
     * 编辑供应链金融申请单
     *
     * <p>审核态流转专用 (按主键更新非空字段)</p>
     *
     * @param apply 申请单 (id 必填)
     * @return 影响行数
     */
    int applyEdit(ScfFinanceApply apply);

    /**
     * 分页查询供应链金融申请
     *
     * @param query 查询条件
     * @return 分页结果
     */
    Page<ScfFinanceApply> applyPage(ScfFinanceApplyQuery query);

    /**
     * 按主键查申请单
     *
     * @param applyId 申请单主键
     * @return 申请单, 无则 null
     */
    ScfFinanceApply apply(Long applyId);

    /**
     * 账号下指定产品类型是否存在待审核申请
     *
     * @param financeType 金融产品类型
     * @param accountId   供应商账号ID
     * @return true=存在待审核申请
     */
    boolean existsAuditing(ScfFinanceTypeEnum financeType, Long accountId);

    /**
     * 按账号与产品类型查最新一次申请
     *
     * @param accountId   供应商账号ID
     * @param financeType 金融产品类型
     * @return 最新申请单, 无则 null
     */
    ScfFinanceApply latestApply(Long accountId, ScfFinanceTypeEnum financeType);

    /**
     * 按账号与产品类型查授信额度
     *
     * @param accountId   供应商账号ID
     * @param financeType 金融产品类型
     * @return 额度记录, 无则 null
     */
    ScfFinanceQuota quota(Long accountId, ScfFinanceTypeEnum financeType);

    /**
     * 保存授信额度
     *
     * <p>并发首查由 (账号, 产品类型) 组合唯一索引兜底, 撞索引抛 DuplicateKeyException</p>
     *
     * @param quota 额度记录
     */
    void quotaSave(ScfFinanceQuota quota);
}
