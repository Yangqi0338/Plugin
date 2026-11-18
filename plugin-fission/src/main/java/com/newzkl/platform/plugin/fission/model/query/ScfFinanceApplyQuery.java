package com.newzkl.platform.plugin.fission.model.query;

import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.plugin.fission.model.enums.ScfFinanceTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 供应链金融申请查询
 *
 * <p>平台端与供应商端共用列表查询: accountId 由 controller 按登录端收敛,
 * 供应商端强制只查自己, 平台端可空 (全量)</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class ScfFinanceApplyQuery extends BizPageQuery {
    /**
     * 申请编号
     */
    private String applyNo;
    /**
     * 商家名称 (模糊)
     */
    private String merchantName;
    /**
     * 金融产品类型
     */
    private ScfFinanceTypeEnum financeType;
    /**
     * 审核状态
     */
    private AuditEnum.State auditState;
    /**
     * 审核状态列表 (多值 in 查)
     */
    private List<AuditEnum.State> auditStateList;
}
