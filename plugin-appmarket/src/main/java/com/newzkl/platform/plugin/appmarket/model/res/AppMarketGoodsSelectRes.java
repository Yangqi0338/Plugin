package com.newzkl.platform.plugin.appmarket.model.res;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.annotation.ChainBizNoField;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 应用市场装修选品行出参
 *
 * <p>按「应用 × 商品」出行: 同一铺货行被多个应用选中时出多行, 行内携带所属应用信息;
 * 商品展示信息取自铺货侧当前数据</p>
 *
 * @author noah
 */
@Data
public class AppMarketGoodsSelectRes {

    /**
     * 应用ID
     */
    private Long appId;

    /**
     * 应用名称
     */
    private String appName;

    /**
     * 应用类型
     */
    private AppMarketEnum.AppType appType;

    /**
     * 应用生效时间
     */
    private LocalDateTime effectiveTime;

    /**
     * 铺货 SPU 行 ID (store_goods 主键)
     */
    private Long goodsId;

    /**
     * SPU ID (存证业务编号, 商品审核通过存证以 spuId 取号)
     */
    @ChainBizNoField(bizType = BlockchainEnum.BizType.GOODS_AUDIT, accountType = PurseEnum.User.SUPPLIER)
    private Long spuId;

    /**
     * 商品名称 (SPU)
     */
    private String spuName;

    /**
     * 商品主图 (SPU)
     */
    private String spuImg;

    /**
     * 销售价 (铺货行)
     */
    private Money sellPrice;

    /**
     * 销量 (铺货行真实销量)
     */
    private Integer sellNum;

    /**
     * 上架时间 (铺货行)
     */
    private LocalDateTime upTime;

    /**
     * 铺货上下架状态
     */
    private StoreGoodsEnum.State state;

    /**
     * 平台商品状态
     */
    private SpuEnum.State spuState;

    /**
     * 零售价
     */
    private Money unitPrice;

    /**
     * 渠道商ID
     */
    private Long channelId;

    /**
     * 供应商ID (SPU 归属供应商)
     */
    private Long supplierId;

    /**
     * 品牌ID
     */
    private Long brandId;

    /**
     * 品牌名称
     */
    private String brandName;

    /**
     * 分类ID
     */
    private Long categoryId;

    /**
     * 分类名称
     */
    private String categoryName;
}
