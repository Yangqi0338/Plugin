package com.newzkl.platform.plugin.fission.domain;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.fission.model.dto.ScfFinanceApply;
import com.newzkl.platform.plugin.fission.model.query.ScfFinanceApplyQuery;
import com.newzkl.platform.plugin.fission.model.res.ScfFinanceApplyStatusRes;
import com.newzkl.platform.plugin.fission.model.res.ScfFinanceQuotaRes;

/**
 * 供应链金融申请领域服务
 *
 * <p>供应链金融内联审核模式: 提交/列表/详情/通过/拒绝平铺本服务, 事务落本层,
 * 无审批流引擎、无快照、无 MQ 回调</p>
 *
 * @author noah
 */
public interface ScfFinanceApplyDomain {

    /**
     * 供应商提交供应链金融申请
     *
     * <p>提交约束: 同一产品类型存在待审核 (AUDITING) 申请即拒绝, 不同产品类型互不影响;
     * 被拒后重新提交落新行保留历史</p>
     *
     * @param apply 申请单 (accountId 必填)
     * @return 申请单主键
     */
    Long submitScfFinanceApply(ScfFinanceApply apply);

    /**
     * 分页查询供应链金融申请
     *
     * <p>数据范围由 controller 按登录端收敛后传入, 本层不区分端</p>
     *
     * @param query 查询条件
     * @return 分页结果
     */
    Page<ScfFinanceApply> scfFinanceApplyPage(ScfFinanceApplyQuery query);

    /**
     * 供应链金融申请详情
     *
     * @param applyId 申请单主键
     * @return 申请单
     */
    ScfFinanceApply scfFinanceApplyDetail(Long applyId);

    /**
     * 审核通过
     *
     * @param applyId 申请单主键
     */
    void pass(Long applyId);

    /**
     * 审核拒绝
     *
     * @param applyId 申请单主键
     * @param refuseReason 拒绝原因
     */
    void refuse(Long applyId, String refuseReason);

    /**
     * 供应商授信额度查询
     *
     * <p>垫资代采/应收账款融资各类型额度首次查询随机初始化 (30-100 万整数) 落库固化,
     * 此后不变; 综合授信额度为两类型之和</p>
     *
     * @param accountId 供应商账号ID
     * @return 授信额度出参 (含综合额度)
     */
    ScfFinanceQuotaRes scfFinanceQuota(Long accountId);

    /**
     * 供应商申请情况查询
     *
     * <p>垫资代采/应收账款融资各产品类型固定返回一条, 取该类型最新一次申请;
     * 从未申请的类型审核态为空, 由前端渲染申请入口</p>
     *
     * @param accountId 供应商账号ID
     * @return 申请情况出参
     */
    ScfFinanceApplyStatusRes scfFinanceApplyStatus(Long accountId);
}
