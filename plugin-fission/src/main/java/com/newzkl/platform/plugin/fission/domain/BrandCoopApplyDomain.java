package com.newzkl.platform.plugin.fission.domain;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.fission.model.dto.BrandCoopApply;
import com.newzkl.platform.plugin.fission.model.query.BrandCoopApplyQuery;

/**
 * 品牌共建申请领域服务
 *
 * <p>泽舟共建内联审核模式: 提交/列表/详情/通过/拒绝平铺本服务, 事务落本层,
 * 无审批流引擎、无快照、无 MQ 回调</p>
 *
 * @author noah
 */
public interface BrandCoopApplyDomain {

    /**
     * 供应商提交品牌共建申请
     *
     * <p>提交约束: 存在待审核 (AUDITING) 申请即拒绝; 被拒后重新提交落新行保留历史。
     * 主单与产品资料同事务落库</p>
     *
     * @param apply 申请单 (含产品列表, accountId 必填)
     * @return 申请单主键
     */
    Long submitBrandCoopApply(BrandCoopApply apply);

    /**
     * 分页查询品牌共建申请
     *
     * <p>数据范围由 controller 按登录端收敛后传入, 本层不区分端</p>
     *
     * @param query 查询条件
     * @return 分页结果 (不含产品列表)
     */
    Page<BrandCoopApply> brandCoopApplyPage(BrandCoopApplyQuery query);

    /**
     * 品牌共建申请详情
     *
     * <p>主单查单 + 产品资料列表两次单动作仓储调用后内存拼装</p>
     *
     * @param applyId 申请单主键
     * @return 申请单 (含产品列表)
     */
    BrandCoopApply brandCoopApplyDetail(Long applyId);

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
}
