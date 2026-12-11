package com.newzkl.platform.plugin.platform.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.tenant.infrastructure.tenant.TenantTable;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 渠道商 (总平台视角)
 *
 * <p>与 biz ChannelDO 共用 channel 表, 追加 tenantId 列。
 * tenantId 非空 = 渠道平台客户; null = 普通渠道商。</p>
 *
 * @author KC
 */
@TenantTable
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(value = "channel", autoResultMap = true)
public class PlatformChannelDO extends com.newzkl.platform.base.biz.account.infrastructure.entity.ChannelDO {

    /**
     * 关联租户 ID (tenant 主键)
     * @ext null = 普通渠道商; 非 null = 渠道平台客户
     */
    private Long tenantId;
}
