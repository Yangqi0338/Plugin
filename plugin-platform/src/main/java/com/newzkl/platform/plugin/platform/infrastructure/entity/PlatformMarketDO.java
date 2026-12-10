package com.newzkl.platform.plugin.platform.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.market.infrastructure.entity.MarketDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;

/**
 * 市场 (自营平台侧)
 *
 * <p>与 biz {@link MarketDO} 共用 market 表，追加租户 ID 列。</p>
 *
 * <p>市场表同时包含普通市场与租户专属市场，不能标注 {@code @TenantTable}，
 * 否则普通市场会被租户拦截器过滤；专属市场按 tenantId 由平台侧显式查询。</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(value = "market", autoResultMap = true)
public class PlatformMarketDO extends MarketDO {

    /**
     * 租户 ID (专属市场所属租户; 普通市场为 null)
     */
    @Index
    private Long tenantId;
}
