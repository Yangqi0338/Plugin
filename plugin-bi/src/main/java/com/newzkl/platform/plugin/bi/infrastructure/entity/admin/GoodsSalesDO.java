package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品销售宽表(通用, SKU 粒度)
 *
 * <p>一行 = 一笔成交的一个 SKU 行(增量 delta, 查询侧 SUM 还原), 维度列同时承载
 * 供应商归属({@code supplierId})与渠道归属({@code channelId}), 故**一张表可支撑多端查询**:
 * 平台商品中心按 {@code spuId} 分组且不筛主体、供应商按 {@code supplierId} 过滤、渠道商按 {@code channelId} 过滤;
 * SPU 销量由 SKU 行聚合而得</p>
 *
 * <p>本表为平台全局事实, 不按账号主体分表, 故 {@code userId} 恒空; 端隔离由查询侧按维度列施加。
 * 金额字段为 {@link Money}, 落库 BIGINT(分)</p>
 *
 * <p>表名由 {@code @BITableName} + 实体名解析, 实时表和日表均参与归档</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.ADMIN)
public class GoodsSalesDO extends GoodsSalesFieldsDO {
}
