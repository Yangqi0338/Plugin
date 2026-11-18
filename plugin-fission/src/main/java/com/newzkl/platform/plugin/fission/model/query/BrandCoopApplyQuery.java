package com.newzkl.platform.plugin.fission.model.query;

import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 品牌共建申请查询
 *
 * <p>平台端与供应商端共用列表查询: accountId 由 controller 按登录端收敛,
 * 供应商端强制只查自己, 平台端可空 (全量)</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class BrandCoopApplyQuery extends BizPageQuery {
    /**
     * 申请编号
     */
    private String applyNo;
    /**
     * 商家名称 (模糊)
     */
    private String merchantName;
    /**
     * 拟共建品牌 (模糊)
     */
    private String brandName;
    /**
     * 品牌类目
     */
    private String brandCategory;
    /**
     * 审核状态
     */
    private AuditEnum.State auditState;
    /**
     * 审核状态列表 (多值 in 查)
     */
    private List<AuditEnum.State> auditStateList;
}
