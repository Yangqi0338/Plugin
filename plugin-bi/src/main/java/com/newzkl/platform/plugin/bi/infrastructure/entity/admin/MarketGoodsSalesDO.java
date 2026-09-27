package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 市场商品销售宽表(市场 × 商品)
 *
 * <p>一行 = 一笔成交的一个 SKU 行在**某一个市场**上的增量: 商品归属于哪些市场就按市场各记一份,
 * 跨市场重复计(口径要求), 商品移出市场后已累计的历史值保留。查询侧按市场分组 SUM 还原市场销量/销售额</p>
 *
 * <p>本表为平台全局事实, 不按账号主体分表, 故 {@code userId} 恒空; 金额字段为 {@link Money}, 落库 BIGINT(分)</p>
 *
 * <p>表名由 {@code @BITableName} + 实体名解析, 实时表和日表均参与归档</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.ADMIN)
public class MarketGoodsSalesDO extends MarketGoodsSalesFieldsDO {
}
