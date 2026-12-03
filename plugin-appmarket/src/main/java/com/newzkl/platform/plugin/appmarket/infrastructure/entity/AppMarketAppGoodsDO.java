package com.newzkl.platform.plugin.appmarket.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

/**
 * 应用商品关系
 *
 * <p>应用与 storegoods 的关联真源, 保存时整份替换;
 * 商品的业务语义由应用类型决定, 关系表不再区分作用域;
 * goods_id 建索引供订单侧按商品反查</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(value = "appmarket_app_goods", autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_app_goods", type = IndexTypeEnum.UNIQUE,
                fields = {"appId", "goodsId", "delFlag"})
})
public class AppMarketAppGoodsDO extends BaseDO {

    /**
     * 应用ID
     */
    @ColumnNotNull
    private Long appId;

    /**
     * 商品ID
     * @ext storegoods 主键
     */
    @Index
    @ColumnNotNull
    private Long goodsId;
}
