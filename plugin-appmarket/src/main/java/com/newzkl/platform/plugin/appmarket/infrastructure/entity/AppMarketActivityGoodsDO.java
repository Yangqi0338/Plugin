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
 * 应用活动商品关系
 *
 * <p>活动与 storegoods 的关联真源, 保存时整份替换; goods_id 建索引供订单侧按商品反查</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_activity_goods", type = IndexTypeEnum.UNIQUE, fields = {"activityId", "goodsId", "delFlag"})
})
public class AppMarketActivityGoodsDO extends BaseDO {

    /**
     * 活动ID
     */
    @ColumnNotNull
    private Long activityId;

    /**
     * 活动商品ID
     * @ext storegoods 主键
     */
    @Index
    @ColumnNotNull
    private Long goodsId;
}
