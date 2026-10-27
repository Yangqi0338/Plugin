package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 门店商品销售宽表(门店 × 商品)
 *
 * <p>一行 = 一笔成交的一个 SKU 行在**某一个门店**上的增量, 查询侧按 {@code store_id} 分组 SUM
 * 还原门店总销量。退款不回减、铺货行下架/取消选品不影响已累计事实</p>
 *
 * <p>本表为平台全局事实, 不按账号主体分表, 故 {@code userId} 恒空; 端隔离由查询侧按维度列施加</p>
 *
 * <p>表名由 {@code @BITableName} + 实体名解析, 实时表和日表均参与归档</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.ADMIN)
public class StoreGoodsSalesDO extends StoreGoodsSalesFieldsDO {
}
