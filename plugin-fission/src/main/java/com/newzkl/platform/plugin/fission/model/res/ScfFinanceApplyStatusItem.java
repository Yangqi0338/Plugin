package com.newzkl.platform.plugin.fission.model.res;

import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.fission.model.enums.ScfFinanceTypeEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 供应链金融产品申请状态条目
 *
 * <p>快态页产品服务卡片按钮态渲染依据: 每个产品类型固定一条, 取该类型最新一次申请;
 * 从未申请的类型审核态为空, 前端渲染"申请授信"入口</p>
 *
 * @author noah
 */
@Data
public class ScfFinanceApplyStatusItem {

    /**
     * 金融产品类型
     */
    private ScfFinanceTypeEnum financeType;
    /**
     * 最新申请的审核状态
     * @ext 从未申请过为 null
     */
    private AuditEnum.State auditState;
    /**
     * 审核拒绝原因
     * @ext 仅审核状态为未通过时有值
     */
    private String refuseReason;
    /**
     * 最新申请提交时间
     * @ext 从未申请过为 null
     */
    private LocalDateTime applyTime;
}
