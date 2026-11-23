package com.newzkl.platform.plugin.bi.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import org.dromara.autotable.annotation.ColumnNotNull;

import java.time.LocalDateTime;

/**
 * 市场商品渠道选品首上架事实
 */
@Data
@TableName("bi_market_store_goods_listing")
public class MarketStoreGoodsListingDO {

    /**
     * 渠道商 SPU 选品记录主键
     */
    @TableId(type = IdType.INPUT)
    private Long storeGoodsId;

    /**
     * 该选品首次上架业务时间
     */
    @ColumnNotNull
    private LocalDateTime firstListedAt;
}
