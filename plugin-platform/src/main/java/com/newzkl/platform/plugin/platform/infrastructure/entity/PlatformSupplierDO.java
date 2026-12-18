package com.newzkl.platform.plugin.platform.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.tenant.infrastructure.tenant.TenantTable;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 供应商 (总平台视角)
 *
 * <p>与 biz {@link com.newzkl.platform.base.biz.supplier.infrastructure.entity.SupplierDO} 共用 supplier 表，
 * 追加总平台独有的租户归属和审核状态。
 * 渠道平台审核状态直接复用 biz 的 {@code auditState}，不再单独建列。</p>
 *
 * @author KC
 */
@TenantTable
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(value = "supplier", autoResultMap = true)
public class PlatformSupplierDO extends com.newzkl.platform.base.biz.supplier.infrastructure.entity.SupplierDO {

    /**
     * 租户 ID（所属渠道平台）
     */
    private Long tenantId;

    /**
     * 总平台审核状态
     * @ext 渠道平台审核通过后，进入总平台审核队列
     */
    private AuditEnum.State platformAuditState;
}
